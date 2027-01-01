package cn.gekal.spring.template.domain.model;

/** ユーザーの入力値がドメインのルールを満たさない場合の例外です。 */
public class InvalidUserException extends RuntimeException {
  public InvalidUserException(String message) {
    super(message);
  }
}
