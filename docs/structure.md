app/src/main/java/com/lowkey/stickerstudio/
├── MainActivity.kt
├── ui/
│   ├── theme/          # Material-3-Theme, Farben
│   ├── navigation/     # NavGraph: Home ↔ Editor ↔ Pakete
│   ├── home/           # Screen 1: HomeScreen.kt + HomeViewModel.kt
│   ├── editor/         # Screen 2: EditorScreen.kt + EditorViewModel.kt
│   └── packs/          # Screen 3: PacksScreen.kt + PacksViewModel.kt
├── data/
│   ├── StickerSpecs.kt # Telegram-Formate/Limits, zentral
│   └── (später) Room: StickerRepository, Entities, DAOs
└── util/               # Bitmap→WebP-Export, Skalierung
