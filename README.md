# Sticker Studio 🎨

Android-App zum Erstellen von Telegram-Stickern.

## Features (geplant)
- Statische Sticker: PNG/WEBP, 512 px, < 512 KB
- Animierte Sticker: GIF → WebM (VP9), TGS-Ansicht (Lottie)
- Editor: Freistellen, Text, Emojis, Zeichnen
- Stickerpaket-Verwaltung & Telegram-Upload (Bot API / @Stickers)

## Tech Stack
- Kotlin, Jetpack Compose, Material 3
- minSdk 26 (Android 8.0), Room, ML Kit (geplant)

## Screens
1. **Home** – Schnellstart: neues Stickerpaket, Import, zuletzt bearbeitet
2. **Editor** – Canvas mit Freistellen, Text, Emojis, Export
3. **Pakete** – Liste der Stickerpakete, Sticker-Vorschau, Upload/Export

## Roadmap
- [ ] Phase 1: Compose-Fundament, Navigation, Bildimport
- [ ] Phase 2: Editor + WEBP-Export (512 px)
- [ ] Phase 3: GIF → WebM, Lottie-Preview
- [ ] Phase 4: Room-Paketverwaltung, Bot-API-Upload

## Telegram-Spezifikationen (zentral in `app/src/main/java/.../StickerSpecs.kt`)
| Typ | Format | Größe | Limit |
|---|---|---|---|
| Statisch | PNG/WEBP | 512 px (längste Seite) | 512 KB |
| Animiert | TGS (Lottie) | 512 px | 64 KB |
| Video | WebM, VP9 | 512 px, ≤ 3 s | 256 KB |
