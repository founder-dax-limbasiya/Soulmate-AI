# Luna pre-release QA

Status: **NO-GO for production** until the signed release and physical-device tests pass.

## Build evidence

Baseline commit `3ed95583ab779302c81ae5257cd078dd9b03c43f`:
- [Native Android run #7](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46133596109): debug APK, release APK (5,210,689 bytes), AAB, no bundled model weights, artifact upload passed. Preview publishing failed because the runner had no debug keystore.
- [Offline smoke run #4](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46133596126): compact model SHA-256, offline emulator chat, native inference and local Gujarati memory round-trip/deletion passed.
- Signing fix `31bfa955a32a4be5e7086d3ca42c0e96ebe7bc77` generates a disposable test keystore and verifies APK signature and ZIP alignment. A successful post-fix run has not yet been verified.

## Obtain a test build

1. Sign in to GitHub and open [the baseline Android build artifact](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions/runs/46133596109/artifacts/15257994629).
2. Extract the ZIP and install `apk/debug/app-debug.apk` on an ARM64 Android 9+ test device. Do not install the unsigned release APK or AAB.
3. For the minified preview, open [GitHub Actions](https://github.com/founder-dax-limbasiya/Soulmate-AI/actions), select Luna native Android and check for a successful run from the updated branch. If absent, use Run workflow on `luna-compose-offline` if GitHub exposes that workflow. The preview release is not a production-signed build.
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

- [ ] Successful updated native Android workflow and verified preview signature.
- [ ] Verify both ZIP and native ELF 16 KB alignment; package alignment alone is insufficient.
- [ ] Permanent application ID and version code; securely managed publisher upload key (never in Git).
- [ ] Signed release AAB and physical-device release test.
- [ ] Current Play policies, content rating, data safety, privacy disclosures, reporting and internal/required testing.
- [ ] Review model distribution and commercial website/report hosting terms and costs.

Do not mark the draft PR ready for production solely because emulator tests pass.
