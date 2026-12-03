# Luna pre-release QA

Status: **NO-GO for production** until the signed release and physical-device tests pass.

## Build evidence

Baseline commit `3ed95583ab779302c81ae5257cd078dd9b03c43f`:
- [Native Android run #7](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46133596109): debug APK, release APK (5,210,689 bytes), AAB, no bundled model weights, artifact upload passed. Preview publishing failed because the runner had no debug keystore.
- [Offline smoke run #4](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46133596126): compact model SHA-256, offline emulator chat, native inference and local Gujarati memory round-trip/deletion passed.
- Signing fix `31bfa955a32a4be5e7086d3ca42c0e96ebe7bc77` generates a disposable test keystore and verifies APK signature and ZIP alignment. Post-fix build verified below.

Verified candidate `7de6568d53a91dbd7e4d4a7c51c131de14e7232a` (December 2, 2026):
- [Native run #15](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46946616080): APK (5,210,689 bytes unsigned), AAB, payload checks, signing verification, 16 KB ZIP alignment and preview release publication passed.
- [Offline run #7](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46946616024): passed updated smoke suite.
- [Web regression run #2](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46946561765): passed.
- [Published ARM64 preview release](https://github.com/founder-dax-limbasiya/Soulmate-AI/releases/tag/luna-android-preview-7de6568d): test signing only; physical-device and production release gates remain open.

## Obtain a test build

1. Open the [verified preview release](https://github.com/founder-dax-limbasiya/Soulmate-AI/releases/tag/luna-android-preview-7de6568d) and download `Luna-preview.apk`.
2. Install on an ARM64 Android 9+ test phone. Android may require permission to install from the download source; restore that permission afterward.
3. Choose Compact in Settings and download the verified model. Then disable all network access and test Chat. The preview is not a production-signed build. The [updated build artifact](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46946616080/artifacts/15642922777) also contains a debug APK and unsigned release artifacts.
4. Different disposable signing keys may prevent upgrades. Use a spare device or export/record test data before uninstalling; uninstall deletes local models and conversations.

## Physical device checks (all pending)

Record device, Android version, available RAM/storage, APK SHA-256, build commit, date, pass/fail and evidence for each test. Include a budget ARM64 phone and a recent Android phone; include a 16 KB page-size device if available.

- [ ] Clean install and restart; age gate and customization work.
- [ ] Compact (~429 MB) and Balanced (~491 MB) model download/import verify correctly; invalid model rejected.
- [ ] Interrupt download; retry; insufficient storage handled; previous installed model remains usable.
- [ ] After installation disable Wi-Fi and mobile data, enable airplane mode; generate 20 replies and restart offline.
- [ ] Stop generation, background/reopen, rotate, check memory pressure and low-RAM fallback.
- [ ] 30-minute chat: record first-token latency, RAM, crashes/ANRs, battery and temperature.
- [ ] English, Gujarati, Hindi, Hinglish; content controls and platonic mode; no coercive or explicit responses.
- [ ] Offline voice if supported; missing language pack and permission denial handled.
- [ ] Save/restart/delete memories; delete chat and summaries; confirm no unintended network activity or backup.
- [ ] Report category only; confirm developer receipt; reminders and cancellation.
- [ ] TalkBack, light/dark, keyboard and small screen.
- [ ] Website preferences persist normally; storage unavailable/cleared does not prevent loading. Website is a preview, not an offline AI engine.

## Final distribution gates

- [x] Successful updated native Android workflow and verified preview signature for candidate 7de6568d.
- [ ] Verify both ZIP and native ELF 16 KB alignment; package alignment alone is insufficient.
- [ ] Permanent application ID and version code; securely managed publisher upload key (never in Git).
- [ ] Signed release AAB and physical-device release test.
- [ ] Current Play policies, content rating, data safety, privacy disclosures, reporting and internal/required testing.
- [ ] Review model distribution and commercial website/report hosting terms and costs.

Do not mark the draft PR ready for production solely because emulator tests pass.
