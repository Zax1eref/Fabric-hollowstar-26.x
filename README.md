# Hollow Star

A cosmic horror mod about parasites from outer space, for Fabric on Minecraft 26.3.

## v0.26.1: a larva does not bite its host

- A larva no longer bites the body it wants, neither before it jumps on nor while it digs itself in. Since v0.24.1 it did that whenever a player was near.
- While it digs, it bites nobody else either.

## v0.26.0: take it home, if you dare

### Infected blocks are items

- A block that is broken where something grows in it now stays infected: at stage 1 half of them, after that all of them. It looks in your inventory, in your hand and on the ground as it looks in the world. Break it with silk touch or without, both work.
- Every block of the game that can be infected can be had, more than 1,000 of them. They have a tab of their own in creative mode, **Hollow Star Infected Blocks**, and the middle mouse button picks them up infected.
- Put one down and the infection goes on from there. Healthy and infected blocks do not stack with each other.
- What you craft or cut out of infected blocks is infected. A furnace gives something clean, and fire cleans them once they are placed.
- Ores still give their living parts, and food still rots as before.

### Plants that guard the hive

Three plants grow on every hive and up to 6 blocks around it, on its flesh and on infected ground: up to 3 at a young hive, 12 at the oldest. They come slowly out of the ground, never leave their place, and grow back while the heart lives. When it dies, they die.

| Name | Health | What it does | How to survive it |
|---|---|---|---|
| Sunface | 46 to 120 | A flower with a face that turns to you. It spits its teeth from up to 24 blocks away. | It cannot follow you behind a wall. |
| Ribtrap | 60 to 156 | A rib cage that lies open on the ground. It shuts on whoever steps in, and chews. | Look where you walk. Tap sneak to get out. |
| Lungbloom | 50 to 130 | Breathes in and pulls you closer, then breathes out a fog that infects. | Walk away while it breathes in. A mask helps. |

- Fire does two and a half times the damage to them.
- Each has a spawn egg, a voice of its own and a page in the journal, and can be summoned: `/summon hollowstar:sunface`, `hollowstar:ribtrap`, `hollowstar:lungbloom`.
- Hives that exist already grow them too.

## v0.25.0: guards with a head on their shoulders

- Villagers with a flamethrower no longer walk into infected ground to burn it. They start at its edge, burn what is closest first, and what is below their own feet before everything else. On the way to a parasite they burn the ground in front of them.
- They go on until nothing is left: within 24 blocks of them, up to 48 blocks from their workplace or bell, also below grass, on walls and tree trunks and on the surface of water. Their fire goes 10 blocks deep and 10 blocks up a tree, so it does not grow back from there.
- Villagers and wandering traders walk around infected ground if there is another way, and step off it when it reaches them.
- A cleric also cures iron golems before they turn.

## v0.24.1: the closest one

- Whatever hunts looks around twice per second and turns to prey that is clearly closer than the one it is after, less than about 70 % of the distance. It used to stay with the first one until that was dead or gone. The large Hollow and The Xenyx still do not leave a player for an animal, only for a closer player.
- A taken evoker no longer hunts the vexes it calls.

## v0.24.0: villages fight back

- Whoever in a village sees a parasite first runs to the bell and rings it. Everybody who hears it runs into a house and stays there until the last parasite within 32 blocks is gone.
- One villager in four takes out a flamethrower instead. They burn parasites, and infected ground within 12 blocks of them. Their fire hurts nobody else and sets nothing alight. When there is nothing left to burn, they put it away. You cannot get it from them.
- A cleric runs to villagers and wandering traders that a larva got into and heals them before they turn. A cleric has 3 doses of serum. Use a curative serum on a healthy cleric to give them one more.
- A village without a bell has no alarm, so it has guards only for infected ground. Put up a bell.
- A taken magma cube hops as often as a slime, three times as fast as before.
- Parts of the mule, enderman, glow squid, tropical fish and endermite that came loose in stage 4 hold on to the body.

## v0.23.0: run

- Whatever is taken runs as soon as it hunts, about 5.3 blocks per second. Somebody who walks is caught, somebody who sprints just gets away. It leans forward and throws its arms, and what has four legs gallops. Until it has found somebody it walks as before.
- A larva scurries at about 10 blocks per second. Nobody outruns it. Hit it before it jumps.
- Villagers and wandering traders run from everything that is taken and closer than 12 blocks. They used to stand still, because the game keeps a list of what they are afraid of.
- Iron golems attack everything that is taken, even what was a cow, a villager or a creeper. When a villager is attacked, those within 32 blocks come to help.
- The ground below a taken body that lies dead gets infected, in any phase of the world.
- Infected ground infects whoever stands on it, from its first stage on. An animal or villager has a chance of 10, 20 or 30 percent every second, depending on the stage. In a player it rises until it has taken hold. Chitin boots protect.
- From phase 3 on nothing healthy is born on infected ground, not even from a spawner.

## v0.22.2: the ender dragon hunts

- A taken ender dragon looks for prey, people first, and circles above it. From there it dives, bites and throws with its wings, spits fire, and from stage 2 on calls down its rain of rocks. Nobody ever gave it a prey before, so all it did was fly, and its rain was never used.
- In the last moment of a dive it cannot change its way any more. Step aside. It does not land in the middle of the End any more.
- It breaks what it flies through, as every ender dragon does, but spares chests, other blocks with contents and the ground below it.

## v0.22.1: striders walk on lava

- A taken strider walks and hunts on lava. It was told to keep its head above whatever it stands in, so it hopped above the lava and its hunt was broken off again and again.
- The same order also broke off the hunt of land animals and broods in deep water. They swim to their prey now.

## v0.22.0: smooth in Lunar Client

- Taken mobs no longer jerk in Lunar Client. It fills in how a mob looks only once per tick and reuses that for the other pictures, so legs and bodies moved in 20 steps per second while the mob itself glided along. The mod now adds its poses to every picture.
- They are as fast again as in 0.20.0: at most 3.5 blocks per second on land, and the same for swimming, flying, charges and leaps. Being slower never was the cure. Bodies still sway as calmly as in 0.21.0.

## v0.21.1: whole in Lunar Client

- Arms and legs that bend are drawn in Lunar Client with Sodium as well. They were missing there, so mobs hung in the air without legs.

## v0.21.0: half as fast

- Legs and arms no longer grow into long bars. In 0.20.0 the lower half of a limb became wider with every picture while a mob of the same kind was turning, and stayed that way for all of its kind until the game was restarted.
- Whatever hunts on land walks at most 1.8 blocks per second instead of 3.5, slower than somebody who walks. What swims or flies is about 40 percent slower, and so are charges. Charges last longer instead and go about as far as before. Leaps are a quarter slower.
- Bodies move more calmly: loose growths, breathing, swaying and spinning are about half as fast, a blow takes half as long again, and nothing turns by more than 10 degrees in a tick. This goes for the Hollow and the Chrysalis as well.
- A Hollow that flies no longer hangs on a wall. It breaks through what it is caught on, as the others do.
- The claws of the frog and the tail of the cod stay on the body in stage 4, and the bolt of the pillager stays on its bow.

## v0.20.0: knees and elbows

- The legs and arms that a mob had before it was taken were one stiff bar each. They bend now: knees while a foot is in the air, elbows when something is reached for, and the legs of spiders all the time. What has grown on a limb bends with it, and so do armor, wool and clothes.
- The further a body reaches, the calmer it moves. A zombie of stage 4 swings its arms about half as fast when it walks, and turns by at most 7 degrees in a tick instead of 20. This is what looked like images left behind, and nobody has to change a setting to get rid of it.
- The charges of cows, horses and ravagers are up to a third slower, but go as far as before.

## v0.19.0: an egg for everybody

- Every mob of the game now has spawn eggs for its infected self, one for each of the four stages, in a tab of their own: **Hollow Star Spawn Eggs**. The Risen Player, the Chrysalis and the Heart of the Hive have eggs as well.
- `/summon hollowstar:infected_<mob>` works for every mob, such as `/summon hollowstar:infected_creeper`. Add `{Stage:4}` behind the position to choose the stage: `/summon hollowstar:infected_creeper ~ ~ ~ {Stage:4}`
- A Risen Player from a command is a parasite now. Before, it only stood there.
- What walks on land is about a third slower: at most 3.5 blocks per second, as fast as what swims. Legs step more slowly, loose growths wave more slowly, and charges are a quarter slower. Leaps are as fast as before.

## v0.18.0 to v0.18.3: how much time the world has

### Three difficulties

The button **Hollow Star** is on the first page of the world creation screen, below the difficulty of the game.

| | Easy | Medium | Hard |
|---|---|---|---|
| The first star falls | after 7 days | after 3 days | after 10 to 30 minutes |
| A body that is taken begins to turn | on the seventh day | on the third day | at once |
| Breaks between the stars, and the ten phases | 3 times as long | 1.5 times as long | as before |
| To grow to stage 2, 3 and 4 a body has to eat | 90, 240, 540 | 45, 120, 270 | 30, 80, 180 |
| To merge into one of the Hollow it has to eat | 900 | 450 | 300 |
| Three that merge become one that builds hives, or a giant | 1 in 9, 1 in 36 | 2 in 9, 1 in 18 | 1 in 3, 1 in 12 |
| In packs, craters and hives: higher stages, the small Hollow, their queen, the Hollow | 3 times as rare | 1.5 times as rare | as before |
| Hives take root and grow, the giant and the Xenyx come | 3 times as slowly | 1.5 times as slowly | as before |

- A body in which something sleeps looks and behaves as always. Now and then flies come out of it. The scanner shows how many days are left, and it can be cured all that time.
- A night slept through counts as a day passed.
- In a world that exists already: `/gamerule hollowstar:difficulty EASY` (or `MEDIUM`, `HARD`). Worlds from before this version are on Medium. The first star keeps the time it was given when the world began.
- A carcass counts as 5. The larger Hollow still need their phase: those with hives phase 8, the giant phase 9.
- How fast the infection grows inside a player has not changed.
- `/hollowstar infect` still starts the 20 seconds at once.

### Slower hunters

Villagers, wandering traders, foxes, cats and others have a base speed of which the game only uses a part. Once taken they used all of it: a wandering trader ran 40 blocks per second. Now nothing that hunts on legs is faster than a player who walks (since v0.19.0). What flies can be a little faster. Charges are a third slower, and a leap covers at most 16 blocks per second, so it lands short of somebody who is far away.

### Calmer bodies (v0.18.2)

What walks on land looked as if it left images of itself behind. The faster its steps, the less the trunk, the arms and everything that grows out of it swing now. A body turns by at most 20 degrees in a tick instead of being thrown round at once, and the legs of spiders, armadillos, turtles, sniffers, striders, hoglins and wardens step as fast as the ground passes below them. What swims has not changed.

### The vex (v0.18.3)

A taken vex mostly flew about and did nothing. It goes through walls and never stands on the ground, and nearly everything a parasite does needed one of the two.

- It flies at its prey until it reaches it and strikes about once a second, also through a wall. Before, the larger it had grown, the sooner it stopped short.
- It goes to carcasses and eats, marches with its pack, and three grown ones find each other and melt together.
- With nothing to do it stays a few blocks above the ground instead of getting lost in the sky or below the world.
- Its cocoon lies on the ground. Before, it sank up to 50 blocks deep into it.
- One that an evoker has called no longer dies after a minute or two once it is taken.
- It no longer digs holes on its way, because it goes right through.

Bees, phantoms, ghasts and everything else that flies also drop to the ground now while they are taken over, instead of lying in the air.

### The larva

- It swims, and takes what lives in the water too.
- While it digs itself into a body, nothing can hurt it, and it no longer hurts its host.

## v0.17.0: twenty seconds, and the last eighteen

Pictures and two short films with sound are in `docs/turning` and `docs/xenyx`.

### Before stage 1

The 20 seconds between the bite and stage 1 are a scene now, and every mob goes through it the way its body allows.

1. **It feels it (0 to 3 seconds).** It flinches, and something wanders under its skin.
2. **It is ill (3 to 10 seconds).** It staggers with its head low and brings up blood three times. Veins creep over it, and its voice gets deeper and deeper.
3. **It goes down (10 seconds).** From here on it can do nothing any more. Two legs sink to their knees and fall on their face, four legs buckle and fall on their side, a spider rolls onto its back, what flies drops to the ground and lies there limp, a slime goes flat, and a fish drifts belly up.
4. **It is opened (13 to 17 seconds).** What will be its new body breaks out in four pushes, one part after the other, and its own skin gives way in patches.
5. **It is pulled up (18 to 20 seconds).** Something lifts it by its back like a wet coat, and sets it on its feet. It opens its eyes at stage 1.

It can be cured until the very end. A creeper that is ill no longer explodes once it is down.

### The death of the Xenyx

It takes 18.6 seconds instead of 8.5.

1. Its eye turns up to where it came from, and it tries to get back there. It gets four blocks far.
2. It falls. The lowest spikes of its crown break under it, and the other ones come off one by one.
3. Those it is made of die one after the other, while the eye searches the ground, finds you, and does not let go of you.
4. The eye gives way and runs out.
5. What is left is drawn into its own pupil. Then the sky is empty.

### Commands to try it (cheats must be on)

```
/hollowstar infect @e[type=cow]          the 20 seconds begin
/hollowstar star fall                    calls the Xenyx down
/kill @e[type=hollowstar:hive_mind]      the last eighteen seconds
```

## v0.16.0: what grows, what you eat and what you dig up

Pictures are in `docs/harvest`.

Plants no longer keep their shape when they are taken, food looks back at you, and ore turns into parts of a body.

### Plants

128 new shapes for 172 plants and their parts: trees and leaves, saplings, flowers, grass, crops, mushrooms, vines, water plants, corals, and the plants of the Nether and the End. Each has an idea of its own. A poppy is a windpipe with lips, grass is hair with a hand in it here and there, every ear of wheat is a jaw, and bamboo is one finger as long as the forest is high.

- At stage 1 the plant is still itself, but bent and stained. At stage 2 and 3 it has its new shape.
- It costs hardly any frames: a meadow that is wholly taken ran at 118 frames per second in the test, the same as in stage 1.

### Food

40 kinds of food have an infected look and a line of their own. Such food still fills you, but every bite brings 4 to 18% infection, and masks and armor do not help against what you swallow. The vaccine does. Each kind does something on top:

| Food | What happens |
|---|---|
| Apple, melon, raw rabbit, cod, cooked porkchop and rabbit | It bites back: 2 hearts |
| Carrot | Blind for 12 seconds, and somebody stands behind you |
| Potato, cooked mutton, spider eye, suspicious stew | Darkness, and somebody stands behind you |
| Raw beef and porkchop, mushroom stew, glow berries, poisonous potato | It screams, and every parasite within 40 blocks comes |
| Raw chicken | What lived in it digs into you: another 12% |
| Pumpkin pie, steak, cooked salmon, rotten flesh, cake | It eats what you have eaten before |
| Baked potato, rabbit stew, milk, cooked cod, pufferfish | You bring it up again |
| Chorus fruit | It takes you along, to the closest parasite |
| The others | Slow, weak, withering or tired for a while |

How food gets like that:

- it comes from an infected plant or cake: at stage 1 half of it, after that all of it
- it lies for 10 seconds on ground that is wholly taken, or in a chest that is wholly taken
- it is made of something infected, also in a crafter
- it is caught in infected water
- it is the meat of an animal that is turning or at stage 1

What to do with it: a furnace, smoker or campfire makes clean food of it. Planted, it grows infected. Fed to an animal, it infects the animal. A thrown infected egg hatches a larva.

### Ores

An infected ore no longer gives what it used to: at stage 1 half of it has turned, after that all of it. Fortune works as usual, and silk touch still gives the ore block.

| Ore | Gives | In a furnace it becomes |
|---|---|---|
| Coal | Black Lung, which is also fuel for 12 items | Coal |
| Iron | Iron Molar | Iron ingot |
| Copper | Copper Nerve | Copper ingot |
| Gold | Golden Eye | Gold ingot |
| Redstone | Living Clot | Redstone |
| Lapis lazuli | Blue Tongue | Lapis lazuli |
| Diamond | Unborn Diamond | Diamond |
| Emerald | Emerald Gall | Emerald |
| Quartz | Milk Teeth | Quartz |
| Nether gold | Gilded Grub, one for 3 nuggets | 3 gold nuggets |
| Ancient debris | Old Vertebra | Netherite scrap |

The Gilded Grub can be eaten alive: 4 extra hearts for a minute, and 4% infection.

### Made of them

| Item | Recipe | What it does |
|---|---|---|
| Gnawer | 2 Iron Molars, Milk Teeth, 2 mutated bones | A pickaxe a little faster than iron that also mines obsidian. Mining infected blocks repairs it. |
| Nerve Lash | 3 Copper Nerves, mutated bone | Reaches 2.5 blocks farther, slows, and breaks off the move of a parasite once every 3 seconds. Bosses do not care. |
| Spine Blade | 2 Old Vertebrae, mutated bone sword, 2 infected tissue | As strong as netherite. Parasites burn, and you get back three quarters of a heart with each hit. |
| Watching Eye | Golden Eye, 2 Copper Nerves, 2 infected tissue | Closed while you are alone. It opens when a parasite is within 40 blocks and looks at it. |
| Breathing Lung | 4 Black Lungs, Copper Nerve, Living Clot | Breathes for you under water for 40 seconds, then rests for 30. |
| Speaking Tongue | 5 Blue Tongues, Living Clot, venom sac | Parasites take you for one of them for 20 seconds, or until you strike. Then it rests for 90 seconds. |
| Second Heart | 5 Living Clots, Copper Nerve, apex core | Carry it. When you are almost dead it heals you, once a minute, and makes you hungry. |
| Surrogate | Unborn Diamond, suppressant, infected tissue, 6 glass | Carry it. It takes 1% of your infection every 2 seconds, up to 60%. Then it breaks, gives back the diamond and lets out larvae. |
| Bitter Gall (2) | Emerald Gall, venom sac, 2 glass bottles | You bring up 20% of the infection and most of what you have eaten. |

All infected food, all parts and all living items are in the **Hollow Star** tab. There are 5 new sounds and 12 new notes in the journal.

### Names in the journal

Every body that was taken has "Hollow" in front of its real name in the journal: Hollow Cow, Hollow Zombie, Hollow Player, 91 of them. The larva, the small Hollow, the Hollow and the Xenyx never were anything else, so they keep their own names.

## v0.15.0: the infected land

Pictures and a film are in `docs/infected-land`.

The infection no longer stops at craters and hives. It creeps from block to block, over grass, up walls, through houses and trees, and it has no end. If nobody burns it or digs it up, it reaches your home.

### What it does to a block

- Every block of the game that can be infected has an infected look of its own, in 3 stages: stained, half taken, wholly taken. Planks grow gums and teeth, leaves turn to lungs, water turns to blood. Heads look as if their owners had been taken.
- An infected block stays what it was. Doors open, chests keep what is in them, and you can break it. Since v0.26.0 it is still infected when you pick it up.
- Whoever stands on it gets infected, the sooner the further the ground is (since v0.23.0). On ground that is wholly taken an infection never stops to rise. Clothes that protect against infection protect here too.
- Animals and villagers that stand on it are taken without any larva.
- Flies hang over rotten ground, and blood drips from rotten ceilings.

### Where it comes from and how fast it is

It leaks out of the rim of every meteor crater and from under every hive.

| Phase | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
|---|---|---|---|---|---|---|---|---|---|---|
| Blocks a day | 4 | 6 | 10 | 15 | 22 | 30 | 40 | 52 | 70 | 100 |

- From the phase of the packs on it also throws spores, which land 4 to 13 blocks ahead of it.
- It only moves where the world is loaded, so it rests while nobody is near.
- It costs the same in every world, however much is infected, because only the blocks at its edge are awake.

### How to stop it

| What | What it does |
|---|---|
| Shovel, pickaxe, axe | Breaking a block takes the infection with it, into your bag. |
| Fire | Cleans the blocks it touches. |
| Campfire, lava | Nothing within 3 blocks can be infected while it burns. A ring of campfires around a house keeps out the spores too. Water puts campfires out. |
| Flamethrower | Burns the infection out of a block and leaves the block. It does not set your house on fire while there is something to clean. |
| Purge grenade | Cleans everything inside its cloud. |
| Killing the heart of a hive | The land around it gets well within a minute and a half. |
| Killing the Xenyx | All infected land gets well. |

### Commands

- `/hollowstar ground` tells how far the ground under you is taken
- `/hollowstar ground infect <blocks>` infects so many blocks from where you stand
- `/hollowstar ground clean <1-64>` cleans everything within so many blocks
- `/gamerule hollowstar:block_infection_speed 100` is the speed in percent, 0 stops it

It does not spread in Peaceful or while the game rule `mob_griefing` is off.

## v0.14.0: the Xenyx

Pictures and a film are in `docs/xenyx`.

The black star that has hung in the northern sky since the first day is alive, and it is called the Xenyx. It is what everything here belongs to, and the outbreak only ends when it is dead.

### Calling it

- The **Hive Lure** calls it down. Use it under the open sky from phase 6 on. Before that the star is too far away to hear you, and the lure is not used up.
- On the last day (phase 10) it comes on its own after about half a day, and again a day after it has left.
- It falls for about 7 seconds. Nothing can hurt it in the air. Where it lands everybody is thrown back.
- While it is down here the sky is empty: no meteors, no packs, no giants.
- If nobody is within 110 blocks for a minute, it goes back up.

Recipe of the lure: 2 apex cores (top and bottom), 2 hive cores (left and right), 1 alien metal ingot in the middle, infected tissue in the four corners.

### The fight

It has 1024 health and takes only 60 % of every blow, which makes it the strongest of them all. It has six arms and one eye. Every sixth part of its health costs it an arm, and it loses the one that is nearest to whoever struck. The last two come off together. With the arm goes what the arm could do, so you choose what you do not want to see again.

| Move | Needs | What happens | How to survive it |
|---|---|---|---|
| Look at me | the eye | It stares for 4.5 seconds. Whoever looks back falls ill and goes blind. Look for 2 seconds, and somebody with your face and your things comes for you. | Turn away, or stand behind something. |
| Roots | nothing | What hangs from it comes out of the ground around it. | Stay more than 12 blocks away. |
| Come home | parasites within 34 blocks | It breathes in, and eats every parasite it reaches to heal itself. | Kill the small ones first. |
| Every hand | the arm of people | One hand as large as a house falls on you three times, with many small ones around it. | Keep running. |
| Herd without end | the arm of beasts | Bones and mouths run out from it in seven lanes. | Stand between two lanes. |
| Black wind | the wing | Three beats throw you back, and spines rain down. | Get behind a wall. |
| Undertow | the arm of water | It pulls everybody towards itself, over teeth and coral. | Run away from it, or hold on behind a block. |
| Burning sky | the burning arm | Embers rain on you and the ground burns. | Do not stop. Fire resistance helps. |
| Swing the house | the arm of things | It swings a cottage at the place where you stand, and everything in it flies around. | Leave the mark on the ground. |
| Last word | no arms left | Three waves run along the ground and spears come up. | Jump over each wave. |

- When an arm comes off it lies on its roots for 4.5 seconds and takes 60 % more damage. A few bodies come out of the arm.
- It gets used to a weapon like all of the Hollow, and it never gets used to fire.
- With more players every blow does less to it.

### The end

- It takes 18.6 seconds to die. Then the sky is empty and the phase goes back to the beginning.
- Without it none of the others can live. All parasites and hives wither within about a minute.
- No new outbreak begins by itself.
- It leaves the **Heart of the Xenyx**, a nether star, apex cores, hive cores and a lot of everything else.

### Heart of the Xenyx

- While you hold it, in either hand, no parasite attacks you, you cannot be infected, and an infection in you goes away.
- Use it: the heart beats once and throws everything hostile within 9 blocks back, for 18 damage. It rests for 12 seconds.
- Sneak and use it when the star is dead: you give the heart back to the sky, and a new outbreak begins.

### Commands

- `/hollowstar star fall` brings the star down in front of you, whatever the phase is.
- `/hollowstar star rise` sends it back up.
- There is a spawn egg in the **Hollow Star** tab. One that comes out of an egg does not fall first.

### Nothing hangs in the air any more

- In some moves parts of a body came loose from it, most of all when the Tide of Beasts broke like a wave. Its legs and its eye are part of the wave now. ([picture](docs/the-hollow/tide-of-beasts-breaks.jpg))
- Parts that pointed exactly sideways were turned the wrong way in about 130 bodies: rings were broken, and some claws, ribs and eyes sat next to the body. All of them have been built again.
- There is a check for it now: `SHOWCASE=loose` puts every body into every one of its moves and looks for anything that touches nothing.

## v0.13.0: the small Hollow

Pictures and a film are in `docs/small-hollow`.

Eleven small parasites that never had a host. They fall with the meteors, are born in hives and walk with the packs. They do not grow and do not melt together, but the later it is, the stronger they arrive.

| Name | From phase | Health | What it does | How to survive it |
|---|---|---|---|---|
| Face Hugger | 2 | 40 to 104 | Jumps at your face and stays there. You see through its eyes while it feeds. | Press sneak 6 times to pull it off, or let a friend hit it. |
| Burrower | 3 | 72 to 187 | Swims through the ground. Hands come up around you, and then it does. | Leave the spot when the ground moves. |
| Acid Spitter | 3 | 56 to 146 | Throws up acid that eats armor, floors and thin walls. | Hide behind stone, not wood. |
| Hive Tendril | 3 | 120 to 312 | An arm of an old hive. It waits in the ground, holds you and throws you. | Walk 9 blocks around it. It dies with the heart. |
| Screamer | 4 | 56 to 146 | Screams, and every parasite within 64 blocks comes to you. | Kill it first. |
| Bloater | 4 | 52 to 135 | Bursts next to you and leaves a fog that infects. | Shoot it from far away, or burn it: then there is no fog. A mask helps. |
| Nerve Stalker | 5 | 60 to 156 | You hardly see it when you look at it. It waits behind you. | Keep turning around. Put your back to a wall. |
| Bulwark | 5 | 150 to 390 | Nothing goes through its wall from the front. | Get behind it. Let it run into a wall. |
| Blood Nurse | 6 | 64 to 166 | Heals the others through a vein and throws needles. | Kill it before you hurt anything else. |
| Rib Flyer | 7 | 52 to 135 | Dives through you, drops face huggers and shoots its own ribs. | Stand under a roof. |
| Brood Queen | 8 | 598 | Gives birth all the time, and sweeps everything behind her away. | Fire. Kill her first, the young never end. |

- They are weakest up to phase 4, stronger from phase 5 on, and strongest from phase 8 on.
- They are stronger than taken bodies of the same stage, although they are small. They get used to a weapon as the large ones do, their wounds close by themselves (1.2 % every second), and poison and other harmful effects do nothing to them.
- Fire is the answer. It does one and a half times the damage to them (two and a half times to the bloater), nobody gets used to it, and nothing closes for 5 seconds after a burn.
- A face hugger takes a mob after 3.5 seconds. It lets go of a player by itself after 10 seconds.
- Acid does not eat chests or anything as hard as stone, and none of it when the game rule `mobGriefing` is off.
- Tendrils only grow out of hives of age 3 and older.
- There is never more than one brood queen near you. She leads a pack, and leaves an apex core behind.
- Each of them has a spawn egg in the **Hollow Star** tab and a page in the journal.

## v0.12.0: the Hollow

Pictures and a film are in `docs/the-hollow`.

Stage 4 is as far as a taken body gets. From phase 6 on, three of them that have eaten their fill walk up to each other and melt into one skin. After 15 seconds one of **the Hollow** comes out. They are the true parasites: nothing is left of the three, and nobody is inside.

- The three have to be of the same kind: people, beasts, wings, water, the Nether, or things (golems, slimes, spiders and everything else).
- A stage 4 body has to eat on after it is grown: 300 biomass altogether.
- Break or burn the skin open in time and only the three come out, wounded and weak. Fire does 1.5 times the damage to it.
- No more than two of the Hollow live within 96 blocks of each other.

Each kind has three Hollow. Which one comes out depends on how far the world has fallen. They do not grow into each other.

| Kind | From phase 6 | From phase 8, builds hives | From phase 9, one at a time |
|---|---|---|---|
| People | The Choir (528 health) | The Procession (704) | The Giant (968) |
| Beasts | The Wheel (624) | The Mother (832) | The Tide of Beasts (1144) |
| Wings | The Shroud (408) | The Nest (544) | The Second Night (748) |
| Water | The Lure (552) | The Pearl (736) | The Walking Sea (1012) |
| The Nether | The Kiln (624) | The Burning King (832) | The Mountain (1144) |
| Things | The House (672) | The Belfry (896) | The Village (1232) |

- They are always stronger than taken bodies. What comes out has at least a quarter more health than the strongest of the three, and hits at least as hard. Their moves hit harder than any move of stage 4, and their blows infect one and a half times as much.
- The later the phase, the harder they get: up to 27 % more health and damage in phase 9.
- Their wounds close while they fight, 0.3 % of their health every second. Burn them, and nothing closes for 5 seconds.
- Poison, slowness and other harmful effects do nothing to them.
- They do not look for paths. They walk straight at you, through houses and woods and over hills. Obsidian and iron hold.
- They get used to a weapon: the more often one is hit in the same way, the less it hurts. Change weapons, or use fire. They never get used to fire, but those of the Nether do not mind it much.
- Each of them has two or three moves of its own. The journal has a page for every one.
- From phase 6 on some packs are led by one. In phase 9 and 10 a giant comes over the horizon by itself every day or two, and everybody hears it.
- Killing one that builds hives sets the phase back by a day, killing a giant by two days.

### Stage 4 gets tougher

There is no stage left to climb, so from phase 6 on every stage 4 body hardens instead. This also happens to those that were stage 4 already.

| Phase | Health compared to a healthy mob | Damage compared to a healthy mob |
|---|---|---|
| up to 5 | 6 times | 6 times |
| 6 | 7 times | 6.4 times |
| 7 | 8 times | 6.8 times |
| 8 | 9 times | 7.2 times |
| 9 and 10 | 10 times | 7.6 times |

The game allows no mob more than 1024 health. One of the Hollow that should have more, up to 1400, takes less damage from every blow instead. The Wither and the Ender Dragon do not harden.

### Bodies that hang together

Heads, feet, claws and weapons now stay on the neck, leg or arm that carries them when it bends. Before, some of them were left hanging in the air. Bells, lanterns, cages and chains still hang down.

### Plain names in the journal

In the journal a taken cow was simply called Cow. Since v0.16.0 it is a Hollow Cow, see there.

### Commands

- `/hollowstar merge <targets>` melts up to three mobs together at once. The first one decides the kind.
- `/hollowstar cataclysm` sends a giant.
- Every one of the Hollow has a spawn egg in the **Hollow Star** tab, and the scanner tells you when something is Hollow.

## v0.11.0: the parasite journal

Pictures are in `docs/journal`.

Crafted from a book, infected tissue and a feather. Hold it and right-click to open it. The journal tells you nothing you do not know yet: you have to find it out yourself.

| How | What you learn |
|---|---|
| Look straight at a parasite within about 32 blocks | what that stage looks like |
| Use the infection scanner on it, or take a sample with an empty syringe | health, damage, its special move and how to survive it |
| Kill 3 of them | the same as scanning |

- There are 112 pages: every mob in the game, plus the larva, the heart of a hive, the risen body of a player and the Hollow. Each stage has a moving picture. A stage you have never seen is only a black shape.
- Other chapters cover the phases of the world (you can read back, phases still to come are crossed out), meteors and hives, your own body, and the tools.
- From phase 4 on, veins grow into the paper. There are more of them in phase 7 and phase 10.
- When you are more than half infected, somebody else writes in your journal too.
- Turn pages with the mouse wheel, the arrow keys or the lower corners of the page.
- Every player has their own knowledge. It is not lost on death, and it keeps growing even while you carry no journal.

## v0.10.0: hives, and the fire to fight them with

Pictures and a film are in `docs/hives`.

### Hives

From phase 3 on, some parasites of stage 2 and above lie down in the wild and never get up again. That spot becomes the heart of a hive. It is rooted in the ground and beats every 3 seconds, and with every beat its flesh eats further into the land around it.

| Age of the heart | Health | The flesh reaches | Blood knots |
|---|---|---|---|
| 1 | 120 | 7 blocks | 3 |
| 2 | 200 | 12 blocks | 3 |
| 3 | 320 | 18 blocks | 4 |
| 4 | 480 | 24 blocks | 5 |

- It grows faster when something dies on its flesh. In phases 3 and 4 it can reach age 2, in phase 5 age 3, and from phase 7 on age 4.
- Trees inside the hive turn to bone, ribs grow up around the heart, and hive sacs let parasites out when somebody comes close.
- Parasites inside the hive heal with every beat of the heart.
- The world can hold 2 hives in phase 3 and one more with each phase, up to 9. A hive starts 44 to 110 blocks away from you, 150 blocks from the next hive, and never within 64 blocks of your bed.
- A village that loses against the parasites becomes a hive of age 2.
- Every living hive makes the phase of the world pass 5% faster.

### How to kill a hive

1. Destroy all the blood knots first. While even one is left, the heart takes only 10% of the damage.
2. Each time a knot bursts, the heart screams. That calls the parasites within 48 blocks and opens the hive sacs.
3. The heart cannot walk, but it sees you. Roots and teeth come up out of the ground where you stand, and its ribs snap shut on those who come too close. From age 3 on, being stared at by it is enough to blur your sight and infect you further.
4. Below 35% health it beats twice as fast and attacks more often.
5. Fire does 1.5 times the damage to the heart.

When the heart dies, the flesh of the whole hive withers from the middle outwards, the parasites nearby are weak for 10 seconds, and the phase of the world falls back by a full day. It leaves one hive core.

### Fire

| Item | How to use it |
|---|---|
| Flamethrower | Hold right-click. It reaches about 7 blocks and hurts parasites twice as much as anything else. A full tank lasts 20 seconds. |
| Fuel tank | When the fuel is gone, press again and the flamethrower takes a new fuel tank from your inventory. Sneak and right-click to change it early. |
| Purge grenade | Leaves a cloud of fire about 9 blocks wide for 6 seconds. Larvae die at once, hive flesh burns, and mobs that are infected but have not turned yet are cured. |

- If you are infected and stand in the fire of a grenade, the infection drops by about 3% per second. So does your health.
- Burnt ground becomes scorched earth, which a hive cannot take back.
- The infection scanner shows the direction and distance of a hive within 200 blocks. Use it on the heart to see its age and how many knots are left.

### Commands

- `/hollowstar hive create [1-4]` grows a hive nearby
- `/hollowstar hive nearest` tells where the nearest hive is
- `/hollowstar hive kill` kills the heart nearby

## v0.9.0: ten phases of the world

Pictures and a film of the sky are in `docs/phases`.

The world falls apart by itself, phase by phase, starting when the first star falls. If nobody hurries or delays it, phase 10 comes after about 30 days of the game. When a new phase begins, its name appears on the screen, the picture turns dark for a moment, and you hear the star.

| Phase | Days | Highest stage | New ones start at stage | Spawn already infected | What changes |
|---|---|---|---|---|---|
| 1 The Visitor | 2 | 2 | 1 | | a small black dot in the northern sky |
| 2 Incubation | 2 | 2 | 1 | 2% | larvae hunt at night |
| 3 Outbreak | 3 | 3 | 1 | 5% | taken bodies hunt too |
| 4 The Packs | 3 | 3 | 1 | 8% | they hunt day and night, the sun no longer burns them |
| 5 The Villages Fall | 3 | 4 | 1 | 12% | they attack villages in waves, and every stage can break wooden doors |
| 6 Mass Mutation | 4 | 4 | 2 | 18% | three bodies of stage 4 can melt into one of the Hollow, and stage 4 gets tougher from here on |
| 7 The Sky Bleeds | 4 | 4 | 2 | 25% | meteor showers, and those that fly come with the packs |
| 8 Age of the Hive Lords | 4 | 4 | 2 | 33% | the packs reach the Nether, the eye in the sky opens, Hollow that build hives |
| 9 Cataclysm | 5 | 4 | 3 | 45% | the packs reach the End, the Wither and the Ender Dragon can be infected, the sun burns no mob any more, and giants come |
| 10 The Last Day | until the star is dead | 4 | 3 | 60% | there is no daylight any more, and the Xenyx comes down |

Stage 4 is the last stage of a taken body. Phase 10 ends when the Xenyx is killed.

### Hurrying and delaying the phase

| What happens | Time of the phase |
|---|---|
| A parasite takes a body | 15 seconds faster |
| A parasite kills a player or a villager | 1 minute faster |
| A parasite kills an animal or a monster | 6 seconds faster |
| Nobody is left in an attacked village | half a day faster |
| A parasite is killed | 4.5 seconds slower, times its stage |
| An egg is destroyed | 12 seconds slower |
| A meteorite core is destroyed | 1 minute slower |
| A village is defended | half a day slower |

- A phase never passes more than twice as fast or less than half as fast as normal, and it never goes back to the phase before.
- Sleeping through the night counts as the whole night. Peaceful stops the clock.
- The infection scanner also shows the current phase.

### Packs

- A pack appears 30 to 58 blocks away, where you cannot see it, and walks towards you. You always hear it howl first, unless it is made of larvae.
- In phase 2 there are 2 to 4 of them about every 5 minutes, in phase 10 there are 7 to 13 about every 2 minutes.
- Only so many parasites can be around you (8 in phase 2, up to 38 in phase 10). While it is full no new pack comes, so the game does not lag.
- They hunt you deep underground as well, and appear in caves at your own height.

### Attacks on villages

- From phase 5 on, when you are near a village with at least 3 villagers. About every 2 days at first, later every day.
- There is a warning 15 seconds before, then 3 waves come. In phase 7 there are 4 waves, in phase 9 there are 5.
- Kill every wave to become Hero of the Village.
- Since v0.24.0 the villagers help: they ring the bell, hide, burn what comes near and heal each other.

### Commands to try it (cheats must be on)

```
/hollowstar phase                  shows the phase and the time left
/hollowstar phase set 7            jumps to phase 7
/hollowstar pack                   calls a pack
/hollowstar siege                  makes them attack the village nearby
/hollowstar shower                 a meteor shower
/gamerule hollowstar:outbreak_speed 50     the phases pass half as fast, 0 stops them
```

## v0.8.0: special moves and voices for every mob

Pictures from the game are in `docs/moves`.

- Every parasite has one special move of its own, 91 in all, and no two are the same. They use it from stage 2 on, and it becomes stronger, faster or more numerous with each stage.
- After a move it needs to rest for about 7 to 16 seconds. Stage 4 rests 30% less than stage 2.
- Those that need distance jump back before the move if you stand too close.

### How to survive them

- **Every move has a wind-up** of half a second to 2 seconds. It cries out, changes its stance, and the flesh it has grown spreads. When the wind-up ends it aims at the spot where you stand. Run sideways at that moment and most of them miss.
- **Veins in the ground** swell where something is about to come up. When the blood stain in the middle has filled the shape, it hits. **The shadow of a hand with seven fingers** is something about to fall from the sky: the darker the shadow, the closer it is.
- **Watch its body and arms.** While it winds up it crouches, leans back or swells little by little and draws its arms and tentacles back. The further they are drawn back, the sooner it lets go.
- **Hit it hard while it winds up.** If it loses 12% of its full health (at least 6), the move fails and it is stunned for 1.5 seconds.
- **When you are grabbed or swallowed,** press the sneak key 6 times quickly to break free, and it will be stunned. Pressing once is not enough. While you are held, the camera moves back to third person by itself, and returns when you are free.
- **Those that charge** can be lured into a wall they cannot break, which stuns them. A wooden wall holds up to stage 2, a stone wall up to stage 3.
- Special moves infect you as well, depending on how hard each hit is. They do not hurt other parasites.
- The difficulty of the world changes how long they rest: 40% longer on Easy, 15% shorter on Hard.

### Movement

There is a film in `docs/motion/hollow-star-motion.mp4`.

- **Every part of the body has weight.** Tentacles, tails, arms and necks are dragged behind while it walks, swing on when it stops, and slowly swing back. The tip of a tentacle is always later than its root.
- **Walking** comes in 8 ways, depending on the body: dragging its legs, heavy and swaying from side to side, stalking with a winding back, crawling on many legs, hopping, floating, swimming, and slithering without bones. Long legs take long, slow steps and short legs take quick ones, so the feet do not slide over the ground.
- **Eating:** it bends down to the carcass, its claws tear in turns, the mouth opens and bites, then it rears up and rips the flesh out. One bite takes 0.75 seconds.
- **Moves:** a slow wind-up and a quick release. Body, arms, tentacles, head and mouth each have their own timing in every kind of move.
- **People and animals that are being taken** bend over as if they were about to vomit, and lose their balance.

### Sound

All sounds are made by programs written for this mod. Nothing is recorded, and nothing is taken from the game. They work best with headphones. Subtitles can be turned on in the game. A film with sound is in `docs/sounds/hollow-star-sounds.mp4`.

- **Every parasite has its own voice,** also the larva and the players who rise from the dead. Each is the voice of the old animal with somebody else stuck in the same throat. There is a man in the cow, and a child in the panda. They try to tell you something, but it is no language you have ever heard.
- The higher the stage, the deeper the voice. Mobs that are silent in the normal game have a voice now, and the old sounds of the game never come out of a taken body.
- **Before a special move** it breathes in and screams. Use that sound to dodge even with your back to it.
- **When one is close but you cannot see it,** within 40 blocks, there is now and then a sound from that direction: chewing, praying, a crying child. Those sounds do not come once you have it in sight.
- **From 50% infection on** you hear a second heart beating along with your own. From 75% on there are whispers at your ear, somebody standing behind you, and screams far away. Only you can hear them.

### Commands to try it (cheats must be on)

```
/hollowstar strike @e[type=sheep]        uses the special move at once on the nearest prey (stage 2 and above)
```

In Creative mode it does not see you as prey. Put a villager nearby or switch to Survival.

### The move of every mob

2/3/4 is the number for stage 2, stage 3 and stage 4.

**Farm animals and mounts**

| Mob | Move | How to survive it |
|---|---|---|
| Cow | Charges in a straight line, straight through doors. | Step aside, or let it run into a wall. |
| Pig | Its belly swells and bursts, and 2/3/4 larvae come out. | Get 5 blocks away. |
| Sheep | The bone wool stands up and flies off as a fan of spines. | Stand behind something. |
| Mooshroom | Shoots mushrooms into the sky that come down as clouds of spores. | Walk out of the clouds. |
| Goat | Jumps higher than a house and comes down head first. | Leave the blood stain on the ground. |
| Chicken | Backs away and throws eggs that hatch into larvae. | Kill the larvae first. |
| Rabbit | Zigzags through you with ears like blades. | Keep moving. Never stand still. |
| Horse | Runs you down, turns round and does it again, 1/2/3 times. | Dodge each pass, or use a wall. |
| Donkey | Kicks you far away, then the larvae under its saddle fly out. | Do not come close while it winds up. |
| Mule | Four heads breathe in and drag everyone into their mouths. | Run sideways, not straight back. |
| Skeleton horse | Calls whole spines down from the sky, 2/3/4 of them. | Watch for the shadow of a hand and keep walking. |
| Zombie horse | Bites, shakes and does not let go. | Struggle. |
| Camel | The craters on its back fire rocks that have eyes, 3/4/6 of them. | Leave the shadows on the ground. |
| Camel husk | The worm in its hump shoots out, bites and pulls you in. | Dodge before it bites. Struggle if it did. |
| Llama | Sprays acid from left to right. | Get close, or run against the sweep. |
| Trader llama | Throws what is in its crates: bombs, fire, gas, eggs or rotten meat. | Get away from where it lands. |
| Strider | Stamps until the ground breaks in waves. | Jump over the wave. |

**Wild animals**

| Mob | Move | How to survive it |
|---|---|---|
| Wolf | Howls for every parasite within 16/24/32 blocks, then leaps. | Knock it over before the howl ends. |
| Cat | A scorpion tail stings over its own head. Poison and weakness. | Stay more than 5 blocks away. |
| Ocelot | Spins after you like a top made of blades. | Run until it stops. |
| Fox | Its buried siblings push their heads out and bite, closer and closer. One gap stays open. | Find the gap in the ring. |
| Panda | Sucks you in, swallows you whole and spits you out. | Struggle. |
| Polar bear | Beats the ground with both fists. Ice breaks out in a line. | Leave the straight line. |
| Sniffer | Roots stab from below. They follow your smell, even behind walls. | Keep walking. |
| Armadillo | Rolls up and bounces off the walls back at you. | Fight it in the open. |
| Turtle | The volcano on its back erupts. | Get out of reach of the fireballs. |
| Frog | A tongue with claws pulls you into its mouth. | Step aside before the tongue comes out. |
| Axolotl | Grows new organs and heals. What falls off becomes a larva. | Hurt it faster than it heals. |
| Tadpole | Nerves shoot out of its eyes and hold on to you. You cannot move. | Stay out of its sight. |
| Ravager | Runs through everything three times, stamping as it goes. | Lead it into a thick wall. |

**Wings and insects**

| Mob | Move | How to survive it |
|---|---|---|
| Bee | Stings that follow you, 3/5/7 of them. | Get behind a wall. |
| Parrot | Three beaks scream. It pushes you away and makes you dizzy. | Leave the side it faces. |
| Bat | First it gets dark. Then it swoops from every side and drinks. | Listen, and dodge each swoop. |
| Spider | Spits webs and leaps on whoever is stuck. | Do not step on the webs. |
| Cave spider | The bottles of venom on its back burst all around. | Back off. |
| Silverfish | Digs in and comes up right under your feet. | Leave the blood stain on the ground. |
| Endermite | Bites, vanishes and bites again from somewhere else. | Turn towards the sound. |
| Phantom | Snatches you, climbs and lets go. | Struggle before it is high. |
| Vex | 3/5/7 swords line up in the air before they fly. | Wait until they fly, then dodge. |
| Allay | Calls its mother. Pale arms without an end reach down from the sky, ahead of where you walk. | Change direction often. |

**Out of the water**

| Mob | Move | How to survive it |
|---|---|---|
| Cod | Sings you closer, then bites. | Swim away before the song ends. |
| Salmon | Shoots through you again and again and leaves larvae behind. | Dodge sideways. |
| Tropical fish | Stalks with mouths grow into a cage around you, then one comes up in the middle. | Get out before the cage closes. |
| Pufferfish | Swells and sheds its spines in every direction. | Keep your distance. |
| Squid | Its arms pull you in and crush you in a cloud of ink. | Struggle. |
| Glow squid | Hums a lullaby. Whoever hears it swims into its arms. | Swim the other way. |
| Dolphin | Circles you, then cuts through the middle. | Dodge when it turns in. |
| Nautilus | A whirlpool with a mouth in its middle. | Swim out at an angle. |
| Zombie nautilus | Rams you on a jet of foul water. Its shell bursts when it stops. | Let it hit a wall. |
| Guardian | A vessel behind its eye bursts and sprays blood from one side to the other. | Dive under it or swim over it. |
| Elder guardian | The floor under everyone it sees becomes a jaw and closes. | Leave the middle through the gap. |

**People and the dead**

| Mob | Move | How to survive it |
|---|---|---|
| Villager | Preaches. Parasites come, and 1/2/3 healthy mobs are infected. | Knock it over before the sermon ends. |
| Wandering trader | Swaps places with you and leaves you a bomb. | Run the moment you are swapped. |
| Evoker | Hands come out of the ground and hold your legs. | Keep walking. |
| Vindicator | Jumps, and its axe splits the earth in a line. | Step aside. |
| Pillager | A thin line, then the bolt of a huge crossbow. | Leave the line before it fires. |
| Illusioner | Laughs, vanishes and fires from another place. | Look for the dark shadow it leaves. |
| Witch | Her cauldron boils over. Nobody knows what is in the puddles. | Do not stand in them. |
| Zombie villager | Meat hooks on chains, one for each of you. | Step aside before the swing. |
| Risen player | A few cuts with the sword, then a leap. With a bow or crossbow it fires without a pause. | Use a shield, or back off when the cuts end. |
| Zombie | Hugs you and coughs in your face. The infection climbs fast. | Struggle at once. |
| Husk | Falls apart into a swarm of sand that blows through you. Nothing hits it. | Run until it is one body again. |
| Drowned | Throws an anchor on a chain and drags you back. | Dodge before the anchor arrives. |
| Giant | Stamps, and the earth shakes in waves. | Jump over the waves. |
| Skeleton | Fires its own ribs into the sky. They come down as rain. | Leave the shadows on the ground. |
| Stray | Breathes snow. The floor turns to ice. | Get behind it. It turns slowly. |
| Bogged | Plants 4/5/7 mushrooms that explode. | Do not walk near the mushrooms. |
| Parched | Calls a sand worm from under your feet, even behind walls. | Keep walking. |

**The Nether**

| Mob | Move | How to survive it |
|---|---|---|
| Ghast | Weeps acid. | Get under a roof. |
| Blaze | Breathes in and becomes an explosion of fire. | Get more than 5 blocks away. |
| Piglin | Its hollow arm fires gold teeth like a shotgun. | Stay more than 9 blocks away. |
| Piglin brute | 1/2/3 axes that come back. | Mind the way back. |
| Zombified piglin | When one is angry, all within 40 blocks are. | Do not fight near the herd. |
| Hoglin | Throws you up and keeps you in the air. | Do not let the first blow land. |
| Zoglin | Rages at everything 3/5/7 times, then it is spent. | Wait until it is spent, then strike. |
| Wither skeleton | Cuts the air, and the cuts fly on as blades of soot. | Slip between the blades. |
| Magma cube | Jumps high and comes down as breaking lava. | Leave the blood stain on the ground. |

**The others and the bosses**

| Mob | Move | How to survive it |
|---|---|---|
| Slime | Jumps over you and keeps you inside. | Struggle. |
| Sulfur cube | Lets go of suns of sulphur that leave gas behind. | Walk out of the gas. |
| Enderman | Tears a wound into the air beside you, with teeth and hands, even in your house. Larvae come out of it, and then it does. | Leave the blood stain and be ready. |
| Shulker | 4/6/8 shells follow you while it closes its lid. | Put a wall between you. |
| Breeze | A storm of bones carries you round and round. | Back off before it spins. |
| Happy ghast | Laughs like a child. Then nerves pull you close enough to see its teeth. | Stay out of its sight, or struggle. |
| Creaking | A forest of roots closes in ring by ring. | Leave when you see the first ring. |
| Creeper | Throws 3/5/7 bags of gunpowder that stick and explode. | Get away from bags that blink. |
| Iron golem | Picks you up and throws you far away. | Struggle before it throws. |
| Copper golem | Counts down. Then the faces inside it scream in every direction. | Be 4/5/6 blocks away before it is done counting. |
| Snow golem | Throws needles of ice without a pause. | Run circles around it. |
| Warden | Dead faces fly out of its mouth and through walls, 1/2/3 times. | Leave the line it faces. |
| Wither | Spins and spits skulls in spirals with 2/3/4 arms. | Walk with the spiral. |
| Ender dragon | Calls a rain of rocks with eyes down on you. | Leave the shadows on the ground. |

## v0.7.0: drops and recipes

All recipes are in the picture `docs/recipes.png`. They also appear in the recipe book of the game when you pick up an ingredient.

### What parasites drop

The numbers are the average for each kill.

| Material | Stage 1 | Stage 2 | Stage 3 | Stage 4 |
|---|---|---|---|---|
| Infected tissue | 1.5 | 2 | 3 | 4.5 |
| Venom sac | 0.12 | 0.25 | 0.45 | 1.2 |
| Mutated bone | 0.15 | 0.35 | 0.9 | 2 |
| Chitin plate | 0.05 | 0.25 | 0.75 | 3 |
| Apex core (only when a player kills it) | | | | 0.25 |

- Poisonous ones (spider, bee, pufferfish, witch, slime, frog) drop more venom sacs, skeletons drop more bones, and those with a shell (armadillo, turtle, shulker, guardian, iron golem) drop more chitin. Looting helps.
- The normal drops of the mob stay the same, except that all meat and food has rotted into infected tissue. Since v0.16.0 the food of a stage 1 mob is still food, but infected.
- A larva has a 15% chance to drop a larva specimen. With the dissection knife it is about 66%.
- Higher stages give more experience (7 / 11 / 15 / 19).

### Tools

- **Dissection knife:** a parasite killed with it drops one more material. Right-click a carcass to cut another set of materials out of it. The carcass is gone afterwards, so no parasite can eat it.
- **Empty syringe:** right-click a parasite, its carcass, or a mob that is turning. It becomes a sampling syringe, which is needed for the serum. Using the serum gives the empty syringe back.

Apex cores and hive cores are what the hive lure is made of.

## v0.6.0: an infected body of its own for every mob

Pictures from the game are in `docs/infected-looks`: one picture for each kind, from the normal mob through the turning to stages 1 to 4. Pictures of 4 to 6 stage 4 bodies together are in `docs/infected-looks/stage4`.

- Every mob in the game has its own sculpted bodies for stages 1 to 4, each with an idea of its own. The skeleton becomes an archer with a giant bow of bone, the witch has a hat that is a mouth, the zombie villager becomes a stall that sells organs, and the Ender Dragon has several heads.
- The risen body of a player changes with each stage too. At stage 4 the face of the player is still stuck in the middle of its chest, and it still holds their weapon.
- The bodies change their stance, hide what is gone, and move when they walk and attack. Those without hands no longer show what they hold.
- The hitbox grows with the body. A stage 4 chicken is 3.4 blocks tall.
- Baby animals grow up at once when they are taken.
- Larvae can take the Wither and the Ender Dragon only from phase 9 on. To see them earlier: `/hollowstar turn @e[type=wither] 4`

## v0.5.0: infected players

There is a picture in `docs/player-infection-in-game.png`.

### How you get infected

The infection goes from 0 to 100%. It is shown as a row of cells above the hunger bar, and only once you are infected.

- A hit from a stage 1 parasite infects you by 4%, and by 1.5% more for each higher stage. Infected zombies spread it 1.5 times as strongly.
- A larva's bite adds 3%, and has a 35% chance to dig itself in, which adds 20% at once.
- Below 10% your body fights it off. From 10% on it grows by itself, about 6% per minute (slower on Easy, faster on Hard, and on Peaceful it heals).

| Infection | Symptoms |
|---|---|
| 10% | purple veins on your arms and at the edge of the screen |
| 25% | blurred sight now and then, and coughing |
| 50% | blurred sight all the time, weakness, hunger, the sound of a heart |
| 75% | slow, whispers, flesh begins to grow out of you |
| 90% | you lose health little by little |
| 100% | death |

### What happens when you die of it

Your body rises as a parasite within 4.5 seconds. It has your skin, wears your armor and holds the best weapon you had, and it hunts and evolves like any other parasite. Kill it to get every item back. It never despawns, even when you walk far away, and the game tells you where it was last seen when you respawn.

- If a parasite kills you while you are 50% infected or more, your body rises as well. After any other death your items drop as usual.
- A Totem of Undying saves you and brings the infection down to 50%.
- With `keep_inventory` on, the body still rises, but the items stay with you.

### Protection and cure

| Item | Effect |
|---|---|
| Infection suppressant | the infection grows 5 times slower and the symptoms are one step weaker, for 5 minutes |
| Curative serum | removes the infection and leaves an empty syringe. It can be used on other players. |
| Vaccine | no new infection for 10 minutes |
| Infection scanner | shows your infection, the time left and the number of parasites within 32 blocks. Click on anything to examine it. |
| Infection mask | 50% less infection from attacks |
| Chitin armor | another 10% less for each piece, 80% at most together with the mask |

The strength of the blurred sight can be changed under Options > Accessibility > Distortion Effects.

### Commands to try it (cheats must be on)

```
/hollowstar infect @s 60       sets your own infection to 60%
/hollowstar cure @s            cures you
```

## v0.4.0: meteors

There is a picture in `docs/meteor-in-game.png`.

### The fall

- On Hard the first one falls between the evening of day 1 and the evening of day 2 (see v0.18.0 for the other difficulties). After that, each one makes the next come sooner, from 1.5 days on average down to about 7 minutes (a third of a day). Sleeping through the night counts.
- They fall 56 to 112 blocks away from a player, only on land, never within 72 blocks of anybody's bed, and never within 20 blocks of a chest or furnace.
- There is a sound and a message before it falls. Afterwards the game tells you the distance and the direction, and the hot core sends up a tall column of smoke that can be seen from far away.
- On Peaceful there are no meteors. They can be turned off with the gamerule `hollowstar:meteors`, and with `mob_griefing` off they leave no crater.

### The crater

There are 3 sizes of crater. The more meteors have fallen, the more eggs and larvae are inside. If you get there quickly and destroy every egg, that outbreak is over.

| Block | Details |
|---|---|
| Parasite egg | ripens in 2 steps and hatches into 1 or 2 larvae after about 2.5 minutes. A ripe egg hatches at once when prey comes within 4 blocks, unless it sneaks. |
| Meteorite rock | hot after the fall and hurts to stand on. It cools down by itself, or at once in water. 30% chance to drop a meteorite shard. |
| Meteorite core | in the middle of the crater. Drops 4 to 7 meteorite shards and needs an iron pickaxe or better. |
| Scorched earth | drops dirt |

Fire is the best way to destroy eggs (flint and steel, a fire charge or a spreading fire), because nothing comes out. A ripe egg broken by hand lets 1 larva out. With the dissection knife it always drops a larva specimen.

### Commands to try it (cheats must be on)

```
/hollowstar meteor                 calls a meteor down nearby
/hollowstar meteor ~40 ~ ~ 3       calls one down on that spot, size 1 to 3
/hollowstar meteor next            shows when the next one comes
```

## v0.3.0: taking bodies and evolution

The picture `docs/infection-in-game.png` shows the old bodies from before v0.6.0.

### Taking a body

1. A larva jumps on a mob nearby and digs itself in within 3 seconds. Kill the larva before it holds on and the victim is saved.
2. Veins spread over the victim, and it is ill for 20 seconds. It can still be cured by right-clicking it with a curative serum.
3. When the time is over it is a stage 1 parasite.

Every mob in the game can be taken and has an infected body of its own. Mobs from other mods keep their body, and rotten flesh, tentacles, spikes and eyes grow out of it.

### Hunting and evolution

| | Stage 1 | Stage 2 | Stage 3 | Stage 4 |
|---|---|---|---|---|
| Health and damage compared with the normal mob | ×1.5 | ×2.5 | ×4 | ×6 |
| Biomass needed | | 30 | 80 | 180 |
| New abilities | spreads the infection | special move | climbs, breaks wood and glass | breaks stone, heals itself |

- Killing a mob gives 10 biomass, killing a player or a villager 25, eating a carcass 5.
- A hit from a parasite infects a mob with a 25% chance, from an infected zombie with 50%.
- With enough biomass it goes into a cocoon for 10 seconds. It cannot move, takes 50% more damage, and comes out at the next stage with full health.
- Mobs that die near a parasite leave a carcass for 2 minutes. Burn it with flint and steel so that it cannot be eaten.
- The gamerule `mob_griefing` stops them from breaking blocks. They never break chests or other blocks that hold items.

### Commands to try it (cheats must be on)

```
/hollowstar infect @e[type=sheep]        infects them
/hollowstar turn @e[type=sheep] 3        turns them into stage 3 parasites at once
/summon hollowstar:infected_sheep ~ ~ ~ {Stage:3}   one that is infected from the start
/hollowstar evolve @e[type=sheep]        sends them into the cocoon for the next stage
/hollowstar cure @e[type=sheep]          cures those that have not turned yet
```

## v0.2.0: the first parasites

There is an overview in `docs/mobs-overview.png`.

| Parasite | id | Stages | Health | Damage |
|---|---|---|---|---|
| Parasite larva | `hollowstar:larva` | none | 6 | 2 |
| Infected cow | `hollowstar:infected_cow` | 1–4 | 15 / 25 / 40 / 60 | 4.5 / 7.5 / 12 / 18 |
| Infected pig | `hollowstar:infected_pig` | 1–4 | 15 / 25 / 40 / 60 | 3.75 / 6.25 / 10 / 15 |
| Infected zombie | `hollowstar:infected_zombie` | 1–4 | 30 / 50 / 80 / 120 | 4.5 / 7.5 / 12 / 18 |
| Infected spider | `hollowstar:infected_spider` | 1–4 | 24 / 40 / 64 / 96 | 3 / 5 / 8 / 12 |

Every stage has a spawn egg in the **Hollow Star** tab, or use a command such as `/summon hollowstar:infected_cow ~ ~ ~ {Stage:3}`.

## v0.1.0: items and models

There are 29 items in the **Hollow Star** tab of Creative mode, all with 3D models. The dissection knife, the mutated bone sword, the alien metal axe and the chitin armor have their own damage, armor and durability.

## Changing the models

All models and textures are made by the scripts in `tools` (they need Python, numpy and Pillow). Files changed directly in `src/main/resources` are overwritten the next time a script runs.

```
python tools/item_models/build.py              makes all items again
python tools/item_models/build.py hive_core    makes one item again
python tools/mob_models/build.py               makes all parasites again
python tools/mob_models/build.py infected_cow  makes one parasite again
python tools/mob_models/build.py sheep,goat    makes the infected bodies of these mobs again
python tools/block_models/build.py             makes all blocks again (shapes and patterns are in blocks.py)
python tools/block_models/plants_build.py      makes all infected plants again (each plant is a function in plants_book.py)
python tools/block_models/plants_build.py poppy  makes one plant again
python tools/item_models/food.py               makes the pictures and the lines of all infected food again
```

Drops and recipes are made with `python tools/data/build.py`. The numbers and recipes are in that file.

The texts of the journal are in `tools/journal/moves.txt` and `pages.txt`. After changing them, run `python tools/journal/build.py`.

The programs that make the sounds are not in this repository.

What you see while you are infected (the row of cells, the icons of the medicine, the veins at the edge of the screen and the blurred sight) is made with `python tools/screen/build.py`.

Items (`tools/item_models`)

- `items.py` shapes, colors and how each item is held
- `living.py` the parts that come out of infected ores, and what is made of them
- `food.py` infected food
- `armor.py` the armor when it is worn
- `voxel.py` turns them into model files of the game

Parasites (`tools/mob_models`)

- `mobs.py` shapes and movement of the first parasites at each stage
- `brood.py` the small Hollow
- `hivemind.py` the Xenyx
- `flesh.py` parts they share, such as tentacles, spikes, eyes, growths and skin
- `rig.py` the skeleton of the first mobs, and the export into files the game reads
- `eggs.py` the pictures of the spawn eggs
- `taken/` the infected bodies of stages 1 to 4 of every mob and of the player, one file for each group
- `anatomy.py` the organs used in `taken/`, such as petal mouths, skulls, ribs, scythe arms, legs and wings
- `body.py` joins the organs to the skeleton of the mob and exports them (the skeletons are in `skeletons.json.gz`)
- `bodies.py` measures the bodies and sets their size and hitbox
- `growth.py` the tentacles, spikes and eyes that grow on mobs from other mods (where they grow is in `HostGrowth.java`)
- `preview.py` and `show.py` draw pictures of the models without starting the game

The original bodies use the models and textures from the player's own game, so the mod does not ship any of Mojang's files.

The size and hitbox of the cow, pig, zombie and spider are in `ParasiteKind.java`. Those of the other mobs are in `hollowstar_bodies.json`, which `bodies.py` writes.

Movement (`src/main/java/net/anas/hollowstar/client`)

- `Momentum.java` the springs of each body, and what a body does in each kind of move
- `Gait.java` the 8 ways of walking, and bending down to eat
- `Limb.java` tells from the name and place of a part whether it is a leg, arm, tentacle, tail or neck, and moves it accordingly

## Building and testing in the game

```
gradlew build                 makes build/libs/hollow-star-<version>.jar
gradlew runClientGameTest     starts the game by itself, takes pictures and tests everything, without a sound
```

To run only one part, with sound, set the variable `SHOWCASE` to `items`, `mobs`, `infection`, `infection-turning`, `vex`, `meteor`, `phase`, `hive`, `apex`, `brood`, `mind`, `journal`, `loot`, `moves`, `sounds`, `motion`, `loose`, `plants`, `harvest-ores`, `harvest-food`, `harvest-living`, `harvest-looks` or `player` first.

`SHOWCASE=motion-smooth` measures how every part of a body moves between two ticks. `SHOWCASE=motion` takes a picture of every step of the movement, and `python tools/motion/film.py <folder with the pictures> film.mp4` joins them into a film. `python tools/motion/story.py tools/motion/the_hollow.txt <folder with the pictures> film.mp4` does the same for the scenes of `SHOWCASE=apex-film`, with captions and sounds. `small_hollow.txt` belongs to `brood-film` and `xenyx.txt` to `mind-film`.

Every test starts with `NormalView.java`, which sets the normal field of view and makes the window show the whole picture. To check only the window, use `SHOWCASE=view`.
