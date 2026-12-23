# App Store listing

Text to paste into App Store Connect. The number after each field is Apple's limit in characters.

## App information
| Field | Value |
|---|---|
| Name (30) | Collect The Orbs |
| Subtitle (30) | Neon arcade of quick reflexes |
| Bundle ID | com.fabirydel.collecttheorbs |
| SKU | collect-the-orbs-ios |
| Primary language | English (U.S.) |
| Category | Games: Arcade, Action |
| Price | Free |
| Privacy policy URL | https://fabirydel.com/CollectTheOrbs/#privacy |
| Support URL | https://fabirydel.com/CollectTheOrbs/iphone.html |
| Marketing URL | leave empty: the home page is about the Android version, and Apple does not want other platforms in the listing |
| Copyright | 2026 Fabian Rydel |

## English (U.S.)

### Promotional text (170)
Switch your shield's color, catch the matching orbs and survive a neon space run that never stops speeding up. No ads, and it plays offline.

### Keywords (100)
reflex,shield,space,ship,color,switch,match,endless,galaxy,offline,runner,score,fast,casual,glow

### Description (4000)
Match your shield to the orb. Blue catches blue, red catches red, and the wrong color drains your energy.

Hold the left or right side of the screen to fly. Tap the middle to flip your shield. Every 30 seconds the ship charges up and jumps to a faster speed, through 8 tiers.

KEEP BOTH COLORS EVEN
Your score is the color you've caught the least of, so collecting only one gets you nowhere.

TEN POWER-UPS
Double or triple a color, slow everything down, or turn every orb into the color you need.

SPEND YOUR ORBS
- 75 ships, each with its own look
- 10 galaxies to fly through
- Six upgrades: ship speed, a bigger energy bar, more starting energy, power-up slots, starting power-ups and longer power-ups

GAME CENTER
Earn 26 achievements and put your best score on the leaderboard. Signing in is optional.

No ads, no purchases, and it plays offline. In English and Spanish.

Ship art by MillionthVector (Alan Guyant), licensed CC BY 4.0, modified.

## Spanish (Mexico) and Spanish (Spain)
Apple has two Spanish entries: add both and paste the same text. Mexico is also what most of Latin America sees.

### Name (30)
Collect The Orbs

### Subtitle (30)
Arcade de reflejos y neón

### Promotional text (170)
Cambia el color de tu escudo, atrapa los orbes del mismo color y sobrevive a una carrera espacial que nunca deja de acelerar. Sin anuncios, y se juega sin internet.

### Keywords (100)
reflejos,escudo,espacio,nave,color,galaxia,infinito,rápido,puntos,casual,velocidad,orbes

### Description (4000)
Haz coincidir tu escudo con el orbe. El azul atrapa azul, el rojo atrapa rojo, y el color equivocado te quita energía.

Mantén pulsado el lado izquierdo o derecho de la pantalla para volar. Toca el centro para cambiar de escudo. Cada 30 segundos la nave se carga y salta a una velocidad mayor, con 8 niveles.

MANTÉN LOS COLORES PAREJOS
Tu puntuación es el color que menos has recogido, así que juntar solo uno no sirve de nada.

DIEZ PODERES
Duplica o triplica un color, ralentiza todo o convierte cada orbe en el color que necesitas.

GASTA TUS ORBES
- 75 naves, cada una con su propio aspecto
- 10 galaxias para recorrer
- Seis mejoras: velocidad de la nave, más barra de energía, más energía inicial, espacios para poderes, poderes iniciales y poderes más largos

GAME CENTER
Consigue 26 logros y lleva tu mejor puntuación a la clasificación. Iniciar sesión es opcional.

Sin anuncios, sin compras, y se juega sin internet. En español e inglés.

Arte de las naves de MillionthVector (Alan Guyant), con licencia CC BY 4.0, modificado.

## App Privacy
Answer **"No, we do not collect data from this app"**. This version has no ads, analytics or servers; saves stay on the phone, and Game Center is
handled by Apple. If ads are added later, these answers and the privacy policy must change first.

## Age rating
Answer "None" or "No" to everything: no violence, no gambling, no web access, no chat, no user content, no purchases. Not "Made for Kids" (the
privacy policy says the game is not directed to children under 13).

## Content rights
The game contains third-party content: the ship art (CC BY 4.0, credited in the description and on the web page). Finish the licence check of the
galaxy and background art before answering that you have the rights to all of it.

## Notes for App Review
No account is needed. The first run is a short guided tutorial. Game Center sign-in is optional: the trophy and ranking icons on the main menu open
it. Ships, galaxies and upgrades are bought only with orbs collected in the game; there are no in-app purchases.

## Game Center
**Leaderboard:** classic, ID `high_score`, integer, best score, high to low. Name: "Best Score" in English, "Mejor puntuación" in Spanish.

**Achievements:** everything to enter is in `store/ios/achievements/`: `achievements.csv` has one row per achievement (reference name, ID, points, image, and
the name and the texts before and after earning it, in English and Spanish), next to the 1024 x 1024 images Apple asks for. All 26 are visible and can be
earned once. Together they give 815 of the 1000 points allowed. The IDs must match exactly, because the game reports them from `GameCenter.java`, and
they can't be changed later. Made by `python3 tools/art/achievements.py --ios`.
