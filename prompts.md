##prompt 6 (First prompt after establishing baseline)
prompt used: 1.) In GameModel.java, add a list of shield rectangles positioned between the player and the alien formation. Reduce a shield's health when hit by a bullet from either side. Remove the shield when health reaches zero. No Swing imports.

2.) In GameView.java's paintComponent method only, draw the shields from the model's shield list. Use the shield's health value to choose a color from full green to dim red. Do not call any model mutating methods.

3.) In GameModel.java, increase the alien movement speed each time an alien is destroyed. Expose a method the Controller can call to get the current recommended timer interval. Do not touch the View.
fixes: No errors detected
observation: While there doesn't seem to be any coding errors, the alien invaders become way too fast very suddenly. Additionally, there are 3 shields that are awkwardly placed. Reprompted so that the invaders speed increases much more gradually, and so that there are now 5 shields that are evenly spaced horizontally. Much better/balanced readjustment.

##prompt 7
prompt used: Reconfigure the program to implement a start screen that Displays the title text "SPACE INVADERS" towards the top in very large, colorful text. Under the title, display a smaller text that says "PRESS R TO START". If possible, use a futuristic or sci-fi font for all text on the start screen. Furthermore, make sure the text on the start screen and game over screen is center alligned. The game should not begin until the user presses either r or R.
fixes: No errors detected
observation: The font is very tacky and has unappealing gradient, red to blue horizontally. Reprompted to change the start and game over text to Agency FB font, neon green, and much larger.

##prompt 8
prompt used: adjust the appearance of the invaders and the player's ship so that each of the invaders to have eyes, and potentially a mouth. The 3 different invaders should resemble a creature such as an insect, spider, octopus, squid, crab, or a monster of some kind. The player's ship should be more pointed/sharp. Give the ship a bit more detail so that it resembles a space ship.
fixes: No errors detected
observation: The invaders were given very creepy, realistic eyes with sclera + pupils. Reprompted to readjust their art style so that they only have pupils. Player ship shape and color scheme adjusted + engines added to the sides of the bottom. Shields slightly adjusted to better express color corresponding to their health.

##prompt 9
prompt used: Implement a pause menu that suspends all game play. At the top, corresponding to the start and game over screen, there should be text that says "PAUSED". Below it, there should be text corresponding the the text of the lower porrtion of the start and game over screen that says, "PRESS "Alt" to unpause". As such, the alt key should toggle the pause state and menu display.
fixes: 8 errors detected: 1.) Pause state not tracked, fixed by adding a dedicated paused flag. 2.) No Alt toggle handler, fixed by adding an Alt key binding and a togglePause routine. 3.) Gameplay still accepted movement/fire while paused, fixed by gating left/right/fire input when paused. 4.) Game loop kept advancing while paused, fixed by stopping the timer on pause and restarting on unpause. 5.) Pause overlay missing, fixed by adding a PAUSED overlay renderer. 6.) Required pause prompt text was missing, fixed with: PRESS "Alt" to unpause. 7.) Pause menu visibility not wired to view state, fixed by adding a pause-visibility property and setter in the view. 8.) Pause state not reset cleanly on start/restart, fixed by clearing paused state and overlay visibility during start/restart paths.
observation: Alt did not function as intended to toggle between pause and play state. Had to be assessed and fixed, replaced the old unreliable binding: KeyStroke.getKeyStroke(KeyEvent.VK_ALT, 0, false) + adding a global key dispatcher for Alt/AltGr in addition to key bindings

##prompt 10
prompt used: Make it so that the a and d keys can be used for movement like the arrow keys; the a or A key should move the player ship to the left, and the d or D key should move the player ship to the right.
fixes: No errors detected
observation: I initially prompted it to bind w/W to move player ship to left on accdient; Repromted it so that a/A and d/D control player ship movement along with arrow keys for player's preference.

##prompt 11
prompt used: Insert a visual to fill the empty space in the start screen. Insert a large flying saucer / alien space ship in pixel art just beneath the "Press "R" to start" text. Furthermore, beneath the flying saucer, Please insert one of each of the space invaders in a row next to one another, evenly spaced out.
fixes: No errors detected
observation: No programming errors, but multiple repromts to adjust the art, spacing, and models of the invaders and the space ship. Furthermore, added movement to spaceship and invaders on title screen.

##prompt 12
prompt used: Create a sound effect for each time the player fires a bullet? that sounds like a little laser fire, and create a very subtle, quieter sound effect for each time an invader fires a bullet.
fixes: No errors detected
observation: Enemy fire is a little too loud, made quieter to so as not to be overwhelming.

##prompt 13
prompt used: Introduce a dynamic background each screen resembling outerspace; it should be dark blue/purple and contain pixel models resembling stars and planets that move vertically to simulate the player moving through space.
fixes: No errors detected
observation: The background is very effective and visually appealing, however it is absent from the title screen. Repromted to include the background for the title screen as well.

##prompt 14
prompt used: Introduce a a detailed pixel skull that looks damaged, perhaps chipped and or charred, on the game over screen beneath the text... Make it more distinguishabe. It looks good so far, but it could be improved.
fixes: No errors detected
observation: It looked good initially, but not as legible as desired. Repromoted to make it more defined.

##prompt 15
prompt used: Adjust the gameplay so that each time the player loses a life, the player ship explodes, and there is a display that shows how many lives the player has left in all capital letters and prompts the player "PRESS "R" TO RESPAWN".
Each time the Game starts/restarts, there is a text display that says "GAME STARTING IN" at the top in large text. Beneath it, there should be a count down from 3, and once it reaches 0, then the game begins.
fixes: 2 errors detected: 1.) DIM_STARS initializer loop wanted enhanced-for. 2.) BRIGHT_STARS initializer loop wanted enhanced-for. Fix: Replaced both index-based loops with enhanced-for loops over each int[] star, then assigned star[0] and star[1] directly.
observation: Surprisingly implemented very efficiently and cleanly. However, the countdown overlaps with the "GAME STARTING IN" text. Reprompted to fix the graphic overlap.

##prompt 16
prompt used: Once the player dies, make the text displaying the number of lives left and the "PRESS "R" TO RESPAWN" text much larger. Furthermore, make the explosion animation fade out. Lastly, add an explosion sound effect that corresponds once the player loses a life.
fixes: No errors detected
observation: Cleanly implemented, although not satisfied with explosion sound. Furthermore, noticed it does not play explosion sound on last life. Reprompted to improve sound and make sure it plays each time player loses life, including last life.

##prompt 17
prompt used: Each time the player dies and then respawns, reset the position of the invaders to the top, but do not respawn the ones that have been destroyed. Only return them to the top.
fixes: No errors deteced
observation: Very cleanly and easily integrated. I don't notice any glitches, errors, or complications. Once the player loses life, the space invaders return to their initial height, but maintain their increased speed which maintains a balanced challenge.

##prompt 18
prompt used: Once the player defeats all the space invaders, make it so that the enemy space ship at the very top explodes, and then the victory screen displays.
fixes: No errors detected
observation: Once all the invaders are destroyed, the enemy ship explodes, and then the victory screen displays. However, the player can still control the player ship in the background. Further prompted to adjust so that once the player wins or loses, the ship cannot be controlled.

##prompt 19
prompt used: Introduce text to the pause menu, the victory screen, and the game over screen that says "PRESS "M" TO RETURN TO MAIN MENU". As such make it so that only when paused or during the victory/game over screen are displayed, the M/m key returns the player to the start screen.
fixes: No errors detected
observation: Works for the most part, however, it seems that R/r fails to restart and M/m fails to return player to start from the victory display. Adjusted to make commands functional.

##prompt 20
prompt used: Make a brief victory theme that plays when the victory menu displays, and a brief defeat theme that plays when the player gets a game over.
fixes: No errors detected
observation: No errors, however initial themes were too long. Prompted to keep only the first half of victory and defeat theme.

##prompt 21
prompt use: Adjust the script so that there are a total of 3 distinct levels with a unique arrangement of invaders, and as the player proceeds, the number of invaders gradually increases along with their speed and rate of fire. As the game funcions now, the beginning should correspond to level 1. As each level starts, the text should display "LEVEL X STARTS IN", with a countdown from 3 down to 0 and X representing the level number, 1, 2, or 3. Additionally, at the beginning of each level, the shields should replenish.
fixes: No errors detected
observation: It seems to be well implemented, however, further specific adjustments made to levels 2 and 3 to better distinguish them.

##prompt 22
prompt used: For testing purposes, make it so that the P/p key opens a test menu that allows the player to access level 1, 2, 3, and the victory or game over menu depending on what is selected
fixes: No errors detected
observation: Clean implement, only had to make small adjustment to the text size on the test menu and add the option to return to main menu.

##prompt 23
prompt used: Assess the following information for each level: The layout of the invaders, the speed at which they start moving, how they move, the rate at which they fire, and the number of invaders present. Adjust it so that as the player progresses through the game, each level is progressively more difficult that the last, however, make sure that the gameplay is balanced and can still be beat. At level 1, the invaders should start at a slower pace, move somewhat predictably, fire less frequently, and there should be fewer invaders than in levels 2 and 3. As such, each time the player progresses to a higher level, the invaders should be arranged differently, behave more unpredictably, there should be more invaders each level, and they should start the level moving slightly faster than the previous one.
fixes: No errors detected.
observation: No bugs, but the invaders seem to start way too fast on levels 2 and 3. Adjusted so that they start each level with the same speed, but they increase speed at a faster pace progressively. Invaders fire too fast on levels 2, and 3, so speed of fire also adjusted.

##prompt 24
prompt used
fixes:
observation:
