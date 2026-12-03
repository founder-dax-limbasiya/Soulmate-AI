# Luna Android design review

Design method adapted to Compose from [Unslop](https://github.com/heydamir/unslop) by Damir Sokolovsky, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The Android app does not install or ship the Unslop skill.

- Product: a private on-device conversation companion with an optional local memory journal.
- Character: warm, quiet, direct.
- World: a notebook under lamplight, with paper, warm charcoal and a little bronze.
- Moments: the existing portrait at onboarding and in the profile; the conversation itself in Chat.
- Signature: a small on-device model label in the header and a ruled line at the opening of a chat.

## Review

The colorful gradient header, chip-based navigation, and decorative notes competed with the contents. Replace them with a shared neutral palette, a 4 dp spacing rhythm, a quiet selected tab, and one practical action per empty state. Serif headings distinguish the notebook from the compact controls. Keep the existing profile portrait and the chosen avatar as personal content. Settings group storage, appearance, reminders and local data without introducing a server. No decorative motion is added.

The UI preview uses a separate package from both the regular Luna installation and the Speed Test. It retains the on-device speed change, but does not migrate chats or models from either app.
