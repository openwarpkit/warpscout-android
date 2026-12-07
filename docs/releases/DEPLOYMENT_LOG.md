# Deployment log

## 2026-10-25: Android v1.5.2

- Change ID: `WSA-2026-10-25-001`.
- Repository: `openwarpkit/warpscout-android`.
- Code commits: `2bc84efc7c5811fe875a663384a627407daa1657`, `2fe283ff51cf5402a2fa6f52651c3209cf039baa`.
- Release source commit: `cd6338534461b77a5796481ecce5c08d67955d88`.
- Release tag: `android-v1.5.2`, tag object `2fe280031a17fa3b91110312d377f35c28e72d9c`.
- GitHub Actions run: [40228774509](https://github.com/openwarpkit/warpscout-android/actions/runs/40228774509), succeeded.
- GitHub Release: [v1.5.2](https://github.com/openwarpkit/warpscout-android/releases/tag/android-v1.5.2), ID `423635190`, published 2026-10-25 23:11 MSK.
- Artifacts: four ABI/universal APKs, `SHA256SUMS`, and `THIRD_PARTY_NOTICES.md`.
- Result: published and verified through the GitHub release API.

## Android v1.6.0 (2026-11-25)

- Changes `WSA-2026-11-25-001`, `WSA-2026-11-25-002`, and `WSA-2026-11-25-003`.
- Repository `openwarpkit/warpscout-android`.
- Code commits `d0a573ff00832cd6b3a75c94b1a9cddaefe98aff`, `a127a7434b08eb63508b2983fd65ac622832ca5d`, and `14c372722c1768972d8a6ed4b67016a9de9dca7d`.
- Release source commit `14c372722c1768972d8a6ed4b67016a9de9dca7d`.
- Release tag `android-v1.6.0`, tag object `b842ffba7c7d2678eb0bfd522b859f93f4641234`.
- Candidate CI [45690644126](https://github.com/openwarpkit/warpscout-android/actions/runs/45690644126) passed.
- Release workflow [45692447963](https://github.com/openwarpkit/warpscout-android/actions/runs/45692447963) passed, including launch of the signed universal APK on the emulator.
- GitHub Release [v1.6.0](https://github.com/openwarpkit/warpscout-android/releases/tag/android-v1.6.0), ID `458607285`, published 2026-11-25 23:21:04 MSK.
- Published assets with GitHub IDs and SHA-256 digests.
  - `SHA256SUMS`, ID `793007535`, SHA-256 `22622a5efe961f7f39e60def27b11c6ed8fae6d0de166b30ca433ca054fe3139`.
  - `THIRD_PARTY_NOTICES.md`, ID `793007529`, SHA-256 `af5878d89fe4df1494fafb15558f5b5d9aa9747e44594b765aa88335ff0bf5cc`.
  - `warpscout-android_1.6.0_arm64-v8a.apk`, ID `793007530`, SHA-256 `997b0e551ade6d957c1435791cd4dbbddb39526f5d1bfa3feafea49559b4b173`.
  - `warpscout-android_1.6.0_armeabi-v7a.apk`, ID `793007532`, SHA-256 `04fd118b588d67813f497b0ef2abae4b5816c64e6758c083afea42988a1188d5`.
  - `warpscout-android_1.6.0_universal.apk`, ID `793007524`, SHA-256 `819fd0a0c6aa536c15123a101cb1405e97998ef901ea5e125e08312a646c8c30`.
  - `warpscout-android_1.6.0_x86_64.apk`, ID `793007539`, SHA-256 `11929692f7006eaa7848cf6c4cb432faae4c3f3c585335b6c83e5c2daeb30da6`.
- All four APKs use the v1.5.2 signing certificate. The APK and notices digests match `SHA256SUMS`.

## Android v1.7.0 (2026-12-03)

- Change `WSA-2026-12-03-001` in `openwarpkit/warpscout-android`.
- Release source `2af0ccce086371e5e1e529998feef9e30b0718c7`, tag `android-v1.7.0`, tag object `83f90a9914d50818a457828354bcb25a01ec8aca`.
- Upstream `vernette/warpscout` v0.18.0 at `484fdf9a8e022a0a06fc451b8906057788cfa256`.
- [Candidate CI](https://github.com/openwarpkit/warpscout-android/actions/runs/47023875788) and [release workflow](https://github.com/openwarpkit/warpscout-android/actions/runs/47029813429) passed. The signed universal APK launched on the emulator.
- [GitHub Release v1.7.0](https://github.com/openwarpkit/warpscout-android/releases/tag/android-v1.7.0), ID `467231492`, published 2026-12-03 06:54:11 MSK. The published English and Russian notes match the approved tag message.
- All four downloaded APKs report version `1.7.0` (`1007000`) and match the v1.6.0 signing certificate, SHA-256 `9aa1cad220ba62c483148af605a3bd04c10cc9a4d8ce2e64fc8b7eca32eb834b`. The release asset digests and checksum manifest were verified.
- Published assets with GitHub IDs and SHA-256 digests.
  - `SHA256SUMS`, ID `825405898`, SHA-256 `ad5dc5e802ca6812d7890f9dd6cbe15fd28898b7320c31d2cb779fe31f7887fe`.
  - `THIRD_PARTY_NOTICES.md`, ID `825405897`, SHA-256 `af5878d89fe4df1494fafb15558f5b5d9aa9747e44594b765aa88335ff0bf5cc`.
  - `warpscout-android_1.7.0_arm64-v8a.apk`, ID `825405906`, SHA-256 `18d1f8162c3f0d70d7609995a84fb7d774f7959cb79bbe47c16620fd501162a7`.
  - `warpscout-android_1.7.0_armeabi-v7a.apk`, ID `825405901`, SHA-256 `8396076ca6c3030bd77f990528d01621403d1eb3186c350e70e3ceaa7041cdc8`.
  - `warpscout-android_1.7.0_universal.apk`, ID `825405904`, SHA-256 `fdd90a9cf8d7d5a04a124aa9f4c26203b6dc9b87eb5f1aa8c7c4e56fe39487b2`.
  - `warpscout-android_1.7.0_x86_64.apk`, ID `825405900`, SHA-256 `6e6ef6bb7dc5a027aa47489a176dbc2ce4ba2f5f9da50419cef185e50c8db870`.

## Android v1.8.0 (2026-12-05)

- Change `WSA-2026-12-05-001` in `openwarpkit/warpscout-android`.
- Release source `848db5e9926af5651b9faedb45c31c7ef2f69842`, tag `android-v1.8.0`, tag object `ee07a14fbe3261abfbaf1466ba22446e53a2254d`.
- Upstream `vernette/warpscout` v0.18.0 at `484fdf9a8e022a0a06fc451b8906057788cfa256`.
- [Candidate CI](https://github.com/openwarpkit/warpscout-android/actions/runs/47464086622) passed at `5d78a09f9fb94f0894be69683d3eef594e45a571`. Only the markdownlint gallery allowlist differs from the release source.
- The [release workflow](https://github.com/openwarpkit/warpscout-android/actions/runs/47465894061) built the signed APKs and launched the universal APK on an emulator.
- [GitHub Release v1.8.0](https://github.com/openwarpkit/warpscout-android/releases/tag/android-v1.8.0), ID `469949463`, published 2026-12-05 05:21:23 MSK. Restored the two language headings omitted by tag message cleanup and verified the published notes against the approved text.
- All four downloaded APKs report version `1.8.0` (`1008000`) and match the v1.7.0 signing certificate, SHA-256 `9aa1cad220ba62c483148af605a3bd04c10cc9a4d8ce2e64fc8b7eca32eb834b`. Asset hashes match the GitHub release API and checksum manifest.
- Published assets with GitHub IDs and SHA-256 digests.
  - `SHA256SUMS`, ID `834895860`, SHA-256 `f013f379ed3316024d4d7aa919713939d25d3b21828ad940a914d141576b99be`.
  - `THIRD_PARTY_NOTICES.md`, ID `834895862`, SHA-256 `af5878d89fe4df1494fafb15558f5b5d9aa9747e44594b765aa88335ff0bf5cc`.
  - `warpscout-android_1.8.0_arm64-v8a.apk`, ID `834895861`, SHA-256 `616c4fc2184d785b7aded5876d9338e0d199c8bb99805926b36e065ade49cafa`.
  - `warpscout-android_1.8.0_armeabi-v7a.apk`, ID `834895865`, SHA-256 `a96a39c601cc60238afabdae1d9853d933cacb906b3da901b2a42cacb8abba81`.
  - `warpscout-android_1.8.0_universal.apk`, ID `834895867`, SHA-256 `9b23397339fac21760770a6a5e55ae8d21591de22099a22b181d13d1be23c013`.
  - `warpscout-android_1.8.0_x86_64.apk`, ID `834895863`, SHA-256 `befd921ac9f2f486a88803de854698c2f5bfa78ab681dcc95f0b11a9105f468d`.

## Android v1.8.1 (2026-12-06)

- Change `WSA-2026-12-06-001` in `openwarpkit/warpscout-android`.
- Release source `6416c5869b5962fc30a594f1cb6b8d22faecc8ad`, tag `android-v1.8.1`, tag object `6b357388a02dc44d1f846e1d5b5f2449352d61b5`.
- Upstream `vernette/warpscout` v0.18.0 at `484fdf9a8e022a0a06fc451b8906057788cfa256`.
- [Candidate CI](https://github.com/openwarpkit/warpscout-android/actions/runs/47608477451) passed on the release commit.
- The [release workflow](https://github.com/openwarpkit/warpscout-android/actions/runs/47611308480) built the signed APKs and launched the universal APK on an emulator.
- [GitHub Release v1.8.1](https://github.com/openwarpkit/warpscout-android/releases/tag/android-v1.8.1), ID `470921096`, published 2026-12-06 08:15:38 MSK. The English and Russian notes matched the approved tag message.
- All four downloaded APKs report version `1.8.1` (`1008001`) and match the v1.8.0 signing certificate, SHA-256 `9aa1cad220ba62c483148af605a3bd04c10cc9a4d8ce2e64fc8b7eca32eb834b`. Asset hashes match the GitHub release API and checksum manifest.
- Published assets with GitHub IDs and SHA-256 digests.
  - `SHA256SUMS`, ID `839594569`, SHA-256 `13b2922b64b21e68cde48a41f6dd78de3ca6982a9a472b4eeb70c4a71d5b09b3`.
  - `THIRD_PARTY_NOTICES.md`, ID `839594564`, SHA-256 `af5878d89fe4df1494fafb15558f5b5d9aa9747e44594b765aa88335ff0bf5cc`.
  - `warpscout-android_1.8.1_arm64-v8a.apk`, ID `839594565`, SHA-256 `5585116895f9794b42c4bb426c5a0d5e0180cf152325320569151b62167d786a`.
  - `warpscout-android_1.8.1_armeabi-v7a.apk`, ID `839594567`, SHA-256 `87f03f34dd089b894421f4c1caa424cb24fae2de8272ffe0e2cd725195e21aaf`.
  - `warpscout-android_1.8.1_universal.apk`, ID `839594563`, SHA-256 `63e298e218edb6ee8ce365f7dd6f23a5b9d876c861011040a50ab567a81cfb62`.
  - `warpscout-android_1.8.1_x86_64.apk`, ID `839594570`, SHA-256 `fdd563d7aa58e53fa113c435964b146e0a1de6f5c6654809344ea6a4bbddad42`.


## Android v1.9.0 (2026-12-07)

- Changes `WSA-2026-12-07-001` and `WSA-2026-12-07-002` in `openwarpkit/warpscout-android`.
- Release source `ee047106eb6c8f9953acc328a0881340dd20b49a`, tag `android-v1.9.0`, tag object `f5b8ad0ade1c15ad8d4386bccf5c910d5bee163d`.
- Upstream `vernette/warpscout` v0.19.0 at `2ffee8fe30466cd08e3e4a840df8b4252ef9b287`.
- [Candidate CI](https://github.com/openwarpkit/warpscout-android/actions/runs/47868776824) passed on the release commit.
- The [release workflow](https://github.com/openwarpkit/warpscout-android/actions/runs/47870737576) built the signed APKs and launched the universal APK on an emulator.
- [GitHub Release v1.9.0](https://github.com/openwarpkit/warpscout-android/releases/tag/android-v1.9.0), ID `472618210`, published 2026-12-07 19:56:28 MSK. The English and Russian notes matched the approved text.
- All four APKs report version `1.9.0` (`1009000`) and match the v1.8.1 signing certificate, SHA-256 `9aa1cad220ba62c483148af605a3bd04c10cc9a4d8ce2e64fc8b7eca32eb834b`. Asset hashes match the GitHub release API and checksum manifest.
- Published assets with GitHub IDs and SHA-256 digests.
  - `SHA256SUMS`, ID `846521914`, SHA-256 `2bbed9db742740c630c728942ce9b910dd2226ed3f8025de0d7516ffe7be6ece`.
  - `THIRD_PARTY_NOTICES.md`, ID `846521913`, SHA-256 `af5878d89fe4df1494fafb15558f5b5d9aa9747e44594b765aa88335ff0bf5cc`.
  - `warpscout-android_1.9.0_arm64-v8a.apk`, ID `846521920`, SHA-256 `b736be6a8554d72d352f671d5173a15ec564488b19c5a1c12cfab2b08832ece1`.
  - `warpscout-android_1.9.0_armeabi-v7a.apk`, ID `846521932`, SHA-256 `a15f8e4f9f8f647acf896829989779c1341c7ecb60a0a4236cbd22b8de9438f3`.
  - `warpscout-android_1.9.0_universal.apk`, ID `846521918`, SHA-256 `220e7dc60fbe36343e4ffc6b55979874792c5c3eb6c33af0f684a25297c7fe59`.
  - `warpscout-android_1.9.0_x86_64.apk`, ID `846521923`, SHA-256 `01d16af365eddce81f0a838c2621c9e5e54fe936e11d9b59f445b3afa4a44dcc`.
