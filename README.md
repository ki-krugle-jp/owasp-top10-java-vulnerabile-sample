# OWASP Top 10 Web Java Vulnerable Demo

このリポジトリは、隔離環境専用の意図的に脆弱な試験用 Java / Web アプリケーションです。実運用は禁止です。脆弱性検出ベンチマーク用途を前提にしており、既知の脆弱性を安全な実装へ修正しないでください。

## 目的と前提

- OWASP Top 10 Web 2021 と OWASP Top 10 Web 2025 の全カテゴリに対応する脆弱性サンプルです。
- Java 17 標準 API のみで構成した軽量なソケットベース HTTP サーバです。
- SAST / CodeRAG / Graph Index / セキュリティレビューで検出しやすいよう、各クラスに OWASP コメントを残しています。
- 外部システムへの攻撃や本番利用を目的に使わないでください。

## ビルド方法

```bash
./build.sh
```

## 実行方法

```bash
./run.sh 8080
```

## smoke-test 方法

```bash
./smoke-test.sh
```

## エンドポイント一覧

```text
GET  /health
POST /login
GET  /catalog/search?q=...
GET  /catalog/view?id=...
POST /orders/create
GET  /orders/view?id=...
POST /orders/refund
GET  /admin/users?role=...
POST /admin/inventory/update
GET  /files/download?path=...
POST /files/upload
GET  /reports/export?name=...
GET  /integrations/fetch?url=...
POST /integrity/plugin/install
POST /integrity/deserialize
GET  /debug/error
```

## OWASP 2021 / 2025 対応表

```text
OWASP 2021
A01 Broken Access Control
A02 Cryptographic Failures
A03 Injection
A04 Insecure Design
A05 Security Misconfiguration
A06 Vulnerable and Outdated Components
A07 Identification and Authentication Failures
A08 Software and Data Integrity Failures
A09 Security Logging and Monitoring Failures
A10 Server-Side Request Forgery

OWASP 2025
A01 Broken Access Control
A02 Security Misconfiguration
A03 Software Supply Chain Failures
A04 Cryptographic Failures
A05 Injection
A06 Insecure Design
A07 Authentication Failures
A08 Software or Data Integrity Failures
A09 Security Logging and Alerting Failures
A10 Mishandling of Exceptional Conditions
```

## カテゴリごとの実装箇所

- A01 Broken Access Control / OWASP 2025 A01: `OrderController.view`, `AdminController.listUsers`, `AdminController.updateInventory`
- A02 Cryptographic Failures / OWASP 2025 A04: `CryptoService.md5`, `CryptoService.encryptCardNumber`, `AuthController.login`, `AuditService.logLoginAttempt`
- A03 Injection / OWASP 2025 A05: `CatalogController.search`, `AdminController.exportReport`, `FileOpsController.download`, `FileOpsController.upload`
- A04 Insecure Design / OWASP 2025 A06: `OrderController.create`, `OrderController.refund`
- A05 Security Misconfiguration / OWASP 2025 A02: `Router.handle`, `App` の `debug=true` 相当挙動, `App` の `/debug/error`, `FileOpsController.download`
- A06 Vulnerable and Outdated Components / OWASP 2025 A03: [third-party-inventory.txt](/C:/Users/ki-krugle-jp/OneDrive/Documents/owasp-top10-java-vulnerabile-sample/third-party-inventory.txt), `IntegrityService.installPlugin`
- A07 Identification and Authentication Failures / OWASP 2025 A07: `AuthController.login`, `AuthController.resolveUser`, `CryptoService.createUnsignedToken`
- A08 Software and Data Integrity Failures / OWASP 2025 A08: `IntegrityService.installPlugin`, `IntegrityService.deserialize`
- A09 Security Logging and Monitoring Failures / OWASP 2025 A09: `AuditService.alertSecurityIncident`, `AuditService.logAuthorizationFailure`, `AuthController.login`
- A10 SSRF / OWASP 2021 A10: `IntegrityService.fetchRemoteContent`
- OWASP 2025 A10 Mishandling of Exceptional Conditions: `App` の `/debug/error`, `AdminController.updateInventory`, `IntegrityService.fetchRemoteContent`

## ファイルとメソッドの観点

- `AuthController.java`: `login`, `resolveUser`
- `CatalogController.java`: `search`, `view`
- `OrderController.java`: `create`, `view`, `refund`
- `AdminController.java`: `listUsers`, `updateInventory`, `exportReport`
- `FileOpsController.java`: `download`, `upload`
- `CryptoService.java`: `md5`, `encryptCardNumber`, `createUnsignedToken`
- `IntegrityService.java`: `fetchRemoteContent`, `installPlugin`, `deserialize`
- `AuditService.java`: `logLoginAttempt`, `logAuthorizationFailure`, `alertSecurityIncident`
- `Router.java`: `handle`
- `App.java`: `/health`, `/debug/error`

## SAST / CodeRAG / Graph Index 向け観点

- 認可欠落は `Request.param(...)` をそのまま認可・対象ユーザー決定に使っている箇所を追跡してください。
- 暗号系は `MD5`, `AES/ECB/PKCS5Padding`, ハードコード鍵、Base64 トークン、平文ログ出力を起点に追跡してください。
- インジェクション系は文字列連結された SQL 風クエリ、`ProcessBuilder` のシェル実行、`Path.resolve` 後の検証欠落、XML パーサ初期化のデフォルト設定に注目してください。
- サプライチェーンと整合性は `URL.openStream`, `Files.copy`, `ObjectInputStream`, `HttpURLConnection` を基点にたどれます。
- 例外処理は fail-open、stacktrace 返却、例外握りつぶしに注目してください。

## 実行コマンド例

```bash
chmod +x build.sh run.sh smoke-test.sh
./build.sh
./run.sh 8080
./smoke-test.sh
```

## 注意事項

- このコードは脆弱性検出試験用です。
- 既知の脆弱性を修正しないでください。
- 実サービスへの転用、外部向け公開、本番ネットワーク接続は禁止です。
- smoke-test は `127.0.0.1` のみを対象にします。
