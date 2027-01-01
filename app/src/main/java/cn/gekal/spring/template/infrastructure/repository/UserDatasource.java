package cn.gekal.spring.template.infrastructure.repository;

import cn.gekal.spring.template.domain.model.DuplicateEmailException;
import cn.gekal.spring.template.domain.model.User;
import cn.gekal.spring.template.domain.repository.UserRepository;
import cn.gekal.spring.template.infrastructure.repository.mapper.UserMapper;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
public class UserDatasource implements UserRepository {

  private final UserMapper userMapper;

  public UserDatasource(UserMapper userMapper) {
    this.userMapper = userMapper;
  }

  @Override
  public Optional<User> findById(UUID id) {
    return Optional.ofNullable(userMapper.findById(id));
  }

  @Override
  public Optional<User> findByEmail(String email) {
    return Optional.ofNullable(userMapper.findByEmail(email));
  }

  @Override
  public List<User> findAll() {
    return userMapper.findAll();
  }

  @Override
  public void create(User user) {
    userMapper.insert(user);
  }

  @Override
  public User save(User user) {
    try {
      if (userMapper.findById(user.getId()) == null) {
        userMapper.insert(user);
      } else {
        userMapper.update(user);
      }
    } catch (DuplicateKeyException ex) {
      // 事前の重複チェックと保存の間に、同じメールアドレスが登録された場合に備える
      throw new DuplicateEmailException("Email already exists", ex);
    }
    return user;
  }

  @Override
  public void deleteById(UUID id) {
    userMapper.deleteById(id);
  }
}
