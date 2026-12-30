# Montreal Mod, by MontrealYUL

By MontrealYUL. Modules Sonic Rainboom, Compliments, Footsteps, and Atmospherics are by Spoop from Frogware.

MOSTLY AI SLOP!!!!! Purely shitpost client with minimal practical uses. but it has soul and that's what matters.

Modules (category "Monty Mod"): Atmospherics, Sonic Rainboom, Footsteps, Compliments, No Totem, Anti Armor, Elytra Pounce, Retard, and Kush.
ALSO Better Chat has a cool module from Frogware that adds a whispers tab. Cool shit.
Anti Armor returns worn gear to available inventory slots. No Totem returns an offhand totem to inventory, or drops it if the inventory is full and that option is enabled.
Elytra Pounce triggers one bounce on landing after Elytra flight, then disables itself. Sonic Rainboom can optionally use light blue, pink, white, pink, and light blue trail bands. Retard plays its bundled ground-warning sound and displays `retard` when its alert triggers.
Kush renders the centered, textured Fat Joint OBJ model at the mouth in first and third person and can show it on other players. Third-person geometry is submitted in an `AvatarRenderer` layer after applying the vanilla head `ModelPart` transform, so it follows head pitch, yaw, and pose. The head-local mouth offset uses block-space units, and the OBJ's negative-Y ash end points outward from the face. Each custom vertex supplies position, color, UV, overlay, light, and transformed normal data.

"Fat Joint" (https://skfb.ly/p8HON) by 3D Crackhouse is licensed under Creative Commons Attribution (http://creativecommons.org/licenses/by/4.0/).

Build with JDK 25: `./gradlew build`. The jar is written to `build/libs/`.
