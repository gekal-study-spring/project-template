package cn.gekal.spring.template.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cn.gekal.spring.template.domain.model.DuplicateEmailException;
import cn.gekal.spring.template.domain.model.User;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

/** MapperのSQLとテーブル定義の整合を、実際のPostgreSQLで検証します。各テストの変更はロールバックされます。 */
@MybatisTest
@Import({PostgresTestConfiguration.class, UserDatasource.class})
class UserDatasourceDatabaseTest {

  private static final LocalDateTime CREATED_AT =
      LocalDateTime.of(2026, 1, 2, 3, 4, 5, 678_901_000);

  @Autowired private UserDatasource userDatasource;

  @Test
  void save_withNewUser_shouldInsertAllFields() {
    User user = newUser("testuser", "test@example.com");

    userDatasource.save(user);

    assertThat(userDatasource.findById(user.getId()))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(user);
  }

  @Test
  void save_withExistingUser_shouldUpdateUser() {
    User user = userDatasource.save(newUser("before", "before@example.com"));
    user.setUsername("after");
    user.setEmail("after@example.com");

    userDatasource.save(user);

    User found = userDatasource.findById(user.getId()).orElseThrow();
    assertThat(found.getUsername()).isEqualTo("after");
    assertThat(found.getEmail()).isEqualTo("after@example.com");
    assertThat(found.getCreatedAt()).isEqualTo(CREATED_AT);
    // updated_at はDBのトリガーが更新する
    assertThat(found.getUpdatedAt()).isAfter(CREATED_AT);
    assertThat(userDatasource.findAll()).hasSize(1);
  }

  @Test
  void save_withNewUserAndDuplicateEmail_shouldThrowException() {
    userDatasource.save(newUser("user1", "same@example.com"));
    User duplicate = newUser("user2", "same@example.com");

    assertThatThrownBy(() -> userDatasource.save(duplicate))
        .isInstanceOf(DuplicateEmailException.class);
  }

  @Test
  void save_withExistingUserAndDuplicateEmail_shouldThrowException() {
    userDatasource.save(newUser("user1", "user1@example.com"));
    User user2 = userDatasource.save(newUser("user2", "user2@example.com"));
    user2.setEmail("user1@example.com");

    assertThatThrownBy(() -> userDatasource.save(user2))
        .isInstanceOf(DuplicateEmailException.class);
  }

  @Test
  void save_withLongTopLevelDomain_shouldSatisfyCheckConstraint() {
    User user = userDatasource.save(newUser("testuser", "test@example.technology"));

    assertThat(userDatasource.findById(user.getId())).isPresent();
  }

  @Test
  void findByEmail_shouldReturnAllFields() {
    User user = userDatasource.save(newUser("testuser", "test@example.com"));
    userDatasource.save(newUser("other", "other@example.com"));

    assertThat(userDatasource.findByEmail("test@example.com"))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(user);
  }

  @Test
  void find_whenUserDoesNotExist_shouldReturnEmpty() {
    assertThat(userDatasource.findById(UUID.randomUUID())).isEmpty();
    assertThat(userDatasource.findByEmail("none@example.com")).isEmpty();
  }

  @Test
  void findAll_shouldReturnAllUsers() {
    User user1 = userDatasource.save(newUser("user1", "user1@example.com"));
    User user2 = userDatasource.save(newUser("user2", "user2@example.com"));

    assertThat(userDatasource.findAll())
        .usingRecursiveFieldByFieldElementComparator()
        .containsExactlyInAnyOrder(user1, user2);
  }

  @Test
  void deleteById_shouldDeleteOnlySpecifiedUser() {
    User user1 = userDatasource.save(newUser("user1", "user1@example.com"));
    User user2 = userDatasource.save(newUser("user2", "user2@example.com"));

    userDatasource.deleteById(user1.getId());

    assertThat(userDatasource.findAll()).extracting(User::getId).containsExactly(user2.getId());
  }

  private static User newUser(String username, String email) {
    return new User(UUID.randomUUID(), username, email, CREATED_AT, CREATED_AT);
  }
}
