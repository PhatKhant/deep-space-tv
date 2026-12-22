# Credits

## CleanYourTV

Deep Space began with [CleanYourTV](https://github.com/Gathin23/cleanyourtv) by
[Gathin](https://github.com/Gathin23), a project that removes the bloatware and adverts from Android TV
and replaces the home screen with a clean one. It was the starting point for this project: it is what
cleaned up the TV Deep Space was made on, its launcher was the home screen Deep Space replaced, and its
tools installed Deep Space over the network.

Deep Space is a separate app, written from scratch, and contains no CleanYourTV code. It is not
affiliated with or endorsed by CleanYourTV. If you like the idea of a TV without adverts, start there:
[cleanyour.tv](https://cleanyour.tv). CleanYourTV is copyright (c) 2026 Gathin, under the
[MIT licence](https://github.com/Gathin23/cleanyourtv/blob/main/LICENSE).

## Pictures

The pictures come from the [NASA Image and Video Library](https://images.nasa.gov). NASA material is
generally not subject to copyright in the United States; see
[NASA's media usage guidelines](https://www.nasa.gov/nasa-brand-center/images-and-media/).
NASA, ESA and the others named here do not endorse this project.

Two pictures are under a Creative Commons licence, which requires you to keep their credit:

- **Jupiter, from Juno:** enhanced image by Kevin M. Gill (CC BY), based on images provided courtesy of
  NASA/JPL-Caltech/SwRI/MSSS. [Original](https://science.nasa.gov/photojournal/jupiter-marble).
- **Spiral Galaxy:** ESA/Hubble & NASA, D. Calzetti, under
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) as
  [ESA/Hubble's terms](https://esahubble.org/copyright/) set out.

Changes made: every picture was cropped or resized to 16:9. The planets were also centred on a black
background, and all but the backlit Saturn had their darkest tones deepened to match it.

### Home screen (`app/src/main/assets/space`)

| File | Picture | Credit | Source |
|---|---|---|---|
| `carina.jpg` | Cosmic Cliffs, Carina Nebula | NASA, ESA, CSA, STScI | [carina_nebula](https://images.nasa.gov/details/carina_nebula) |
| `orion.jpg` | Chaos at the Heart of Orion | NASA/JPL-Caltech/STScI | [PIA01322](https://images.nasa.gov/details/PIA01322) |
| `saturn.jpg` | Saturn, from Cassini | NASA/JPL/Space Science Institute | [PIA06193](https://images.nasa.gov/details/PIA06193) |
| `pillars.jpg` | Pillars of Creation, in infrared | NASA, ESA, Hubble Heritage Team (STScI/AURA) | [GSFC_20171208_Archive_e000842](https://images.nasa.gov/details/GSFC_20171208_Archive_e000842) |
| `milkyway.jpg` | The Milky Way Center Aglow with Dust | NASA/JPL-Caltech | [PIA03653](https://images.nasa.gov/details/PIA03653) |
| `mystic.jpg` | Mystic Mountain | NASA, ESA, M. Livio, Hubble 20th Anniversary Team (STScI) | [GSFC_20171208_Archive_e002064](https://images.nasa.gov/details/GSFC_20171208_Archive_e002064) |
| `helix.jpg` | The Helix Nebula | NASA/JPL-Caltech | [PIA15817](https://images.nasa.gov/details/PIA15817) |
| `spiral.jpg` | Spiral Galaxy | ESA/Hubble & NASA, D. Calzetti (CC BY 4.0) | [GSFC_20171208_Archive_e000158](https://images.nasa.gov/details/GSFC_20171208_Archive_e000158) |
| `crab.jpg` | The Crab Nebula | NASA/ESA/JPL/Arizona State Univ. | [PIA03606](https://images.nasa.gov/details/PIA03606) |
| `lagoon.jpg` | Heart of the Lagoon Nebula | NASA, ESA | [GSFC_20171208_Archive_e001955](https://images.nasa.gov/details/GSFC_20171208_Archive_e001955) |

### Screensaver (`app/src/main/assets/planets`)

| File | Picture | Credit | Source |
|---|---|---|---|
| `mercury.jpg` | Mercury, from MESSENGER | NASA/Johns Hopkins APL/Carnegie Institution | [PIA15162](https://images.nasa.gov/details/PIA15162) |
| `venus.jpg` | Venus, from Mariner 10 | NASA/JPL-Caltech | [PIA23791](https://images.nasa.gov/details/PIA23791) |
| `venus-radar.jpg` | Venus beneath the clouds, by Magellan radar | NASA/JPL | [PIA00104](https://images.nasa.gov/details/PIA00104) |
| `earth.jpg` | Earth, from Suomi NPP | NASA | [PIA18033](https://images.nasa.gov/details/PIA18033) |
| `earth-apollo.jpg` | Earth, from Apollo 17 | NASA | [as17-148-22727](https://images.nasa.gov/details/as17-148-22727) |
| `mars.jpg` | Mars, from Viking | NASA/JPL/USGS | [PIA00407](https://images.nasa.gov/details/PIA00407) |
| `jupiter.jpg` | Jupiter, from Cassini | NASA/JPL/University of Arizona | [PIA02873](https://images.nasa.gov/details/PIA02873) |
| `jupiter-marble.jpg` | Jupiter, from Juno | NASA/JPL-Caltech/SwRI/MSSS/Kevin M. Gill (CC BY) | [PIA22946](https://images.nasa.gov/details/PIA22946) |
| `saturn.jpg` | Saturn, from Cassini | NASA/JPL/Space Science Institute | [PIA11141](https://images.nasa.gov/details/PIA11141) |
| `saturn-shadow.jpg` | In Saturn's shadow, from Cassini | NASA/JPL-Caltech/SSI | [PIA17172](https://images.nasa.gov/details/PIA17172) |
| `uranus.jpg` | Uranus, from Voyager 2 | NASA/JPL-Caltech | [PIA18182](https://images.nasa.gov/details/PIA18182) |
| `neptune.jpg` | Neptune, from Voyager 2 | NASA/JPL | [PIA01492](https://images.nasa.gov/details/PIA01492) |

## Weather

[Weather data by Open-Meteo.com](https://open-meteo.com/), under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Temperatures and wind are rounded. Its free
service is for non-commercial use.

## Tour video

The narration in `docs/tour.mp4` is a computer-generated voice, made with
[VoiceStudio](https://github.com/debpalash/VoiceStudio) and its bundled demo voice. The voice model is
[OmniVoice](https://huggingface.co/k2-fsa/OmniVoice) by Han Zhu and coauthors, with an audio tokenizer by
Boson AI and Meta. The model is licensed for non-commercial use (CC BY-NC), so please don't use the video
commercially. The app itself contains no part of it.

## Software

- The [Gradle](https://gradle.org) wrapper, under the Apache License 2.0
- For tests only: [JUnit 4](https://junit.org/junit4/) and [JSON-java](https://github.com/stleary/JSON-java)

App names and icons shown on the home screen belong to their owners. They are read from the TV and are
not part of this project.
