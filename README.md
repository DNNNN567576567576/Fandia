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
- Songs in `app/src/main/assets/content/songs/`. Each file's `source` field links its chart.
  - Diatso, Mokhevis Qalo Tinao, Shkmeris Mta: traditional Georgian folk songs.
  - Suliko: words by Akaki Tsereteli (1840–1915), public domain. The music is attributed to Varinka Tsereteli. The app includes only the words and chord changes, not the melody.
  - Lyrics and chord charts are based on charts from [akordebi.ge](https://akordebi.ge), some transposed to fit the app's chords.
- Chord shapes come from the [hangebi.ge](https://www.hangebi.ge/geo/panduri.html) panduri charts.
- Sounds are synthesised in code, and the icons are hand-drawn vectors. No third-party samples or images are used.
