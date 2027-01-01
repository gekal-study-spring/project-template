# Springプロジェクトの構造テンプレート

このプロジェクトは、Spring Bootを使用したモダンなWebアプリケーションの構造テンプレートです。
レイヤードアーキテクチャを採用し、ドメイン駆動設計（DDD）の考え方を取り入れた構成になっています。
マイクロサービスや小〜中規模のバックエンドアプリケーションの開発に最適です。

## 技術スタック

- **Java**: 21
- **Framework**: Spring Boot 4.0.2 (Spring Boot 3.4+相当)
- **Security**: Spring Security (OAuth 2.0 Resource Server / JWT)
- **Persistence**: MyBatis / PostgreSQL
- **Migration**: Flyway (別モジュールとして分離)
- **Resilience**: Spring Retry
- **Documentation**: TypeSpec → OpenAPI 3 / Redoc (`docs-api/`)
- **Container**: Docker, Docker Compose
- **Quality**: Spotless (Google Java Format)

## アーキテクチャ詳細

本プロジェクトは4層のレイヤードアーキテクチャを採用しています。

### 1. プレゼンテーション層 (`presentation`)
- 外部とのインターフェース（REST API）を担当します。
- **主要な責務**: リクエストの受け取り、バリデーション、レスポンスの返却。
- **主要な要素**: `Controller`, `Request/Response DTO`, `GlobalExceptionHandler`.

### 2. アプリケーション層 (`application`)
- ユースケースを実現するためのワークフローを制御します。
- **主要な責務**: トランザクション管理、ドメインオブジェクトのオーケストレーション。
- **特徴**: データベース接続エラー等に対する再試行（`@Retryable`）を実装しています。

### 3. ドメイン層 (`domain`)
- ビジネスロジックとドメイン知識を保持します。
- **主要な要素**: `Model (Entity)`, `Repository Interface`, `Domain Service`, `Domain Exception`.
- 他のレイヤーに依存しない純粋なビジネスロジックを記述します。

### 4. インフラストラクチャ層 (`infrastructure`)
- 技術的な詳細（DBアクセス、外部API連携、設定等）を実装します。
- **主要な要素**: `Repository Implementation (Datasource)`, `MyBatis Mapper`, `Security Config`.

## ディレクトリ構成

```text
.
├── app/                 # メインアプリケーションモジュール
│   ├── Dockerfile       # アプリケーション用Dockerfile
│   ├── src/main/java/   # ソースコード
│   │   └── cn/gekal/spring/template/
│   │       ├── application/      # アプリケーション層（Service, Command/Query）
│   │       ├── domain/           # ドメイン層（Model, Repository Interface, Domain Service）
│   │       ├── infrastructure/   # インフラストラクチャ層（Repository Implementation, Config）
│   │       └── presentation/     # プレゼンテーション層（API Controller, Request/Response）
│   └── src/main/resources/       # 設定、MyBatis Mapper、ローカル用JWT公開鍵
├── migration/           # データベースマイグレーションモジュール（Flyway）
│   ├── Dockerfile       # マイグレーション用Dockerfile
│   ├── config/flyway.toml        # Flyway設定（環境別ブロック）
│   ├── src/main/resources/db/migration/
│   │   ├── schema/               # テーブル定義スクリプト (DDL)
│   │   └── data/                 # 環境別データ・テストデータ (DML)
├── database/            # データベース初期化用スクリプト・Dockerfile
├── local/jwt/           # ローカル専用のJWT秘密鍵（JAR・イメージには含めない）
├── compose.yaml         # Docker Compose設定
├── generate-jwt.sh      # テスト用JWT生成スクリプト
├── apis.rest            # VS Code REST Client用ファイル
└── upgrade.md           # 更新履歴
```

## セットアップと起動方法

### 前提条件
- Docker / Docker Compose
- Java 21 (ローカル実行時)

### クイックスタート (Docker)
以下のコマンドでデータベース、マイグレーション、アプリケーションがすべて起動します。

```bash
docker compose up --build
```

- **APIベースURL**: `http://localhost:18080`
- **APIドキュメント**: `docs-api/` の TypeSpec から生成(`cd docs-api && npm run dev` → <http://localhost:8088>)
- **Actuator**: `http://localhost:18080/actuator`
- **DB接続**: `localhost:15432` (User: `myuser`, Password: `secret`, DB: `template`)

## 開発ガイド

### 認証・認可
Spring Securityを使用したJWTによる認可を実装しています。

- **スコープ**: `users::read`, `users::create`, `users::update`, `users::delete` のスコープに基づいてAPIのアクセス制御を行っています。
- **テスト用JWT**: `./generate-jwt.sh` を実行してトークンを取得し、`Authorization: Bearer <token>` ヘッダーで使用してください。
- **JWT検証鍵**: リポジトリの鍵ペアは公開されているため、`local` プロファイルでのみ有効です。`docker compose` と `./gradlew app:bootRun` では自動で有効になります。IDEから起動する場合は `SPRING_PROFILES_ACTIVE=local` を指定してください。
- **デプロイ環境**: `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI`（または `..._JWT_JWK_SET_URI` / `..._JWT_PUBLIC_KEY_LOCATION`）で検証鍵を指定してください。未指定の場合、アプリは起動に失敗します。

### データベースマイグレーション
`migration` モジュールで一元管理しています。

- **新しいテーブルの追加**: `migration/src/main/resources/db/migration/schema/` に新しい SQL ファイルを追加します。
- **初期データの追加**: 環境別に `migration/src/main/resources/db/migration/data/dev/`、`data/stg/` に追加します。
- **環境の切り替え**: 環境別の設定は `migration/config/flyway.toml` に `[environments.dev]` / `[environments.stg]` として定義されており、環境変数 `ENV` で切り替えます。

詳細は [migration/README.md](migration/README.md) を参照してください。

### 耐障害性 (Resilience)
`UserService` には `@Retryable` が設定されており、一時的なデータベース接続エラー時に自動的にリトライを行います。

### AWS API Gateway 統合
AWS API Gateway 用の OpenAPI 拡張は `docs-api/`(TypeSpec)で定義しています。
- **OpenAPI Extensions**: `docs-api/aws.tsp` により、各オペレーションに `x-amazon-apigateway-integration`(VPC Link)拡張を付与します。
- **CORS プレフライト**: `docs-api/scripts/apigw-cors.mjs` が、ビルド時に各パスへ Mock 統合の OPTIONS を注入します。
- **設定項目**: `docs-api/aws.tsp` の `vpcLinkId` / `albBaseUri` 定数で VPC Link や ALB の情報を設定します。

詳細は [docs-api/README.md](docs-api/README.md) を参照してください。

### コード規約
Gradleの `Spotless` プラグインを使用しています。コミット前にフォーマットを確認してください。

```bash
./gradlew spotlessApply
```

## テスト

JUnit 5 を使用して各レイヤーのテストを実装しています。

```bash
./gradlew test
```

Repository Testの実行にはDockerが必要です。Dockerが起動していない場合、テストは失敗します。

- **Unit Test**: ドメイン層・アプリケーション層のロジック検証
- **Repository Test**: MyBatisのSQL検証 (`@MybatisTest` + Testcontainers)。`migration` モジュールのスキーマを適用した実際のPostgreSQLに対して実行します
- **API Test**: `MockMvc` を使用したエンドポイント検証

## JARの脆弱性スキャン

各モジュールの実行JARをビルドし、Trivyで依存ライブラリの脆弱性をスキャンします。

```bash
./app/build-and-scan.sh
./migration/build-and-scan.sh
```

修正可能なHIGHまたはCRITICALの脆弱性が検出された場合、終了コード`1`で終了します。
実行にはTrivyが必要です（macOSでは`brew install trivy`でインストールできます）。
