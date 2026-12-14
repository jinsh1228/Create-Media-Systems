# Create: Media Systems

様々なメディアをゲーム内で再生可能にするNeoforge向けMod

## 対応環境

- Minecraft 1.21.1 / NeoForge 21.1
- Create 6.0.10^
- Java 21

## ビルド

```bash
./gradlew build
```

## ライセンス

このプロジェクトは[MIT License](./LICENSE)で公開されています。

## 他のMOD向けAPI（音声クリップ）

`org.haruyq.createmediasystems.api` は、ワールドに入れた音声ファイル（16-bit PCM WAV、Ogg Vorbis、1ファイル8 MiBまで）を保管・配信・再生するAPIです。Create: Train Controlling Systems（CTCS）の接近メロディ・発車メロディ・放送がこれを使います。

- サーバー: `CmsAudio.clips(server)`（ファイル一覧）、`CmsAudio.play(players, key, fileId, volume, range, anchor)`、`CmsAudio.playAt(level, pos, key, fileId, volume, range)`、`CmsAudio.stop(players, key)`
- 再生位置（`Anchor`）: `Fixed`（地点。`range`ブロックで消える）、`Listener`（聞き手の周り全体）、`Carriages`（動く車両の中。乗っている人だけに、その車両のスピーカー位置から聞こえる）
- クライアント（設定画面用）: `ClientAudio.clips()`、`ClientAudio.upload(path, name)`、`ClientAudio.delete(id)`、`ClientAudio.onUploaded(listener)`
- ファイルは `<ワールド>/data/create_media_systems/audio/` に内容のSHA-256名で保存され、各クライアントは `cms_audio_cache/` に写しを持ちます。追加・削除にはオペレーター権限（レベル2）かクリエイティブが必要です。
- **つなげて再生**: `CmsAudio.playSequence(players, key, parts, volume, range, anchor)` と `playSequenceAt(...)` は、ファイルIDと `CmsAudio.pause(ms)`（無音）の並びを、サンプリング周波数が違っても隙間なくつなげて1つのクリップとして鳴らします。クライアントは足りないファイルを取り寄せ、全部そろってから鳴らします。
- **音声合成（TTS）**: `Tts.synthesize(server, text)` と `Tts.cached(server, text)` は、VOICEVOX互換エンジン（VOICEVOX・COEIROINK・AivisSpeechなど）で文章をWAVにし、ワールドの音声ファイルとして保存します（同じ文章・声は1回だけ作ります）。サーバーの `config/cms-tts.toml` の `ttsUrl`（空欄で無効、例: `http://127.0.0.1:50021`）と `ttsSpeaker` で指定します。このURLはクライアントへは送られません。1回200文字まで。
