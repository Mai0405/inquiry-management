# 設計メモ

## 目的

ヘルプデスク業務で発生する問い合わせを、受付から完了まで管理する。
電話・メール・口頭で受けた内容が担当者個人の記憶に残るだけにならないよう、
カテゴリ、優先度、状態、担当者、期限、対応履歴を一元管理する。

## 想定利用者

- 社内ヘルプデスク担当者
- 情報システム部門の担当者
- 問い合わせ対応を兼務する社内SE

## MVPの機能

1. 問い合わせの登録
2. 一覧表示（期限順）
3. キーワード検索、状態・カテゴリによる絞り込み
4. 状態変更（未対応 / 対応中 / 保留 / 完了）
5. 対応コメントの追加と履歴表示
6. 期限切れの未完了問い合わせ表示
7. 状態別・カテゴリ別の件数集計（SQLのGROUP BY）

## テーブル

### tickets

| カラム | 型 | 説明 |
| --- | --- | --- |
| id | INTEGER PK | 問い合わせID |
| title | TEXT | 件名 |
| description | TEXT | 内容 |
| requester_name | TEXT | 依頼者（サンプルでは架空の名前） |
| category | TEXT | PC / アカウント / ネットワーク / ソフトウェア / その他 |
| priority | TEXT | 高 / 中 / 低 |
| status | TEXT | 未対応 / 対応中 / 保留 / 完了 |
| assignee | TEXT | 担当者 |
| due_date | TEXT | 対応期限（YYYY-MM-DD） |
| created_at | TEXT | 登録日時 |
| updated_at | TEXT | 更新日時 |
| resolved_at | TEXT | 完了日時 |

### ticket_comments

| カラム | 型 | 説明 |
| --- | --- | --- |
| id | INTEGER PK | コメントID |
| ticket_id | INTEGER FK | 問い合わせID |
| author | TEXT | 記入者 |
| body | TEXT | 対応内容 |
| created_at | TEXT | 記入日時 |

## 工夫点

- SQLはすべてPreparedStatementを使い、SQLインジェクションを防ぐ
- 状態を完了に変更したときだけresolved_atを設定し、完了を取り消すとNULLに戻す
- 期限切れは「完了以外」かつ「due_dateが今日より前」で判定する
- 集計はJava側で数えず、SQLのGROUP BYで行う
- サンプルデータはすべて架空の内容で、実在の個人・企業情報を含まない

## 今後の拡張候補

- Web画面（Spring Boot）への移行
- ログインと権限管理
- CSV出力
- よくある問い合わせのFAQ化
- 対応時間の平均・カテゴリ別傾向のレポート
