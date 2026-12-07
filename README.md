# Fandia

An Android app for learning the panduri (Georgian folk lute): a tuner, chord shapes, songs with chords and a strum lane, a metronome, and a Learn path.

## Build

Open the project in Android Studio, or run:

```
./gradlew assembleDebug
```

## Licence

The code is licensed under the MIT License (see [LICENSE](LICENSE)). The fonts and song content have their own terms, listed below.

## Credits

- Fonts: Noto Sans Georgian and Noto Serif Georgian, © 2022 The Noto Project Authors, SIL Open Font License 1.1 (texts in `docs/licenses/`).
- Songs in `app/src/main/assets/content/songs/`:
  - Diatso, Mokhevis Qalo Tinao, Shkmeris Mta: traditional Georgian folk songs (public domain).
  - Suliko: words by Akaki Tsereteli (1840–1915), traditional melody; public domain.
  - Chord shapes were cross-checked against [hangebi.ge](https://www.hangebi.ge/geo/panduri.html).
- Sounds are synthesised in code, and the icons are hand-drawn vectors. No third-party samples or images are used.
