package cn.gekal.spring.template.domain.model;

/** メールアドレスが他のユーザーと重複している場合の例外です。 */
public class DuplicateEmailException extends RuntimeException {
  public DuplicateEmailException(String message) {
    super(message);
  }

  public DuplicateEmailException(String message, Throwable cause) {
    super(message, cause);
  }
}
