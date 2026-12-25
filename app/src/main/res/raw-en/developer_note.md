As you can see, this is “Ramblings from the Developer,” a page added in (probably) the last release of 2026. I'm going to write a little about the stories behind XenoPowerMeter and some of the design thinking behind it, partly just to keep a record for posterity (lol). First, let's talk briefly about what XenoPowerMeter actually is.

## A Rather Plain Introduction
XenoPowerMeter is an Android host app for the Power-Pico USB power meter. Aside from the one I built myself, if you also used an STM32F411CEU6 to make a similar power meter, the app might actually work for yours too. That said, I doubt anyone besides me is bored enough to do this.

## Why Reinvent the Wheel When There's One Already?
Why did I pick this as my graduation project? The idea goes back to July 2026, right at the start of summer vacation. By then, the school was already arranging the groundwork for our graduation projects: supervisors had been assigned, and group chats were being set up. As soon as the project group was created, my supervisor immediately sent out a shared document and asked us to fill in our chosen topics.

Naturally, I started thinking about what I was going to make. What I had learned in university so far clearly wasn't enough to build something that even looked halfway interesting, so I decided to find an open-source project to use as a reference. Right around then, while searching Bilibili for microcontroller graduation projects, I came across Youzhaji's Power-Pico USB power meter. This looked great—it was polished and had real presence, and as something of a gadget enthusiast, I figured a little device that could measure power might actually come in handy day to day. So in the end I chose this project as my reference.

But after confirming my topic, I didn't rush to fill in that online document. No one else had put anything down yet, so what was the hurry? No hurry at all. As the saying goes, “the bird that sticks its head out gets shot”—and I was not going to be that bird. I had assumed that once we confirmed our topics during the summer, September would bring the tense, exciting phase of actually working on the project. That was pure wishful thinking. Asking us to confirm our topics was the only thing my supervisor did all summer; after that, nothing. The group stayed completely silent throughout the break, with nobody saying a word. Later I asked my roommates and found out that their supervisors hadn't said anything at all after setting up the group. Mine had at least been nudging us to confirm our topics.

## A Little Lotus Bud Peeks Out, and a Dragonfly Is Already Perched on Top
My supervisor didn't speak again until November, but I certainly wasn't idle in the meantime. I couldn't find an internship, and I couldn't spend every day lounging around the dorm either, so I decided to get an early start on my graduation project. I began in early September, right after the semester started: I bought the various materials, ordered everything I needed from JLCPCB, and got straight to work. I didn't know much about hardware, so from the start I planned to focus mainly on the software.

The project obviously couldn't keep the original Power-Pico name. That year I finished Xenoblade Chronicles X, a wonderful sci-fi open-world JRPG that I really love. In the game, humanity has maxed out all sorts of technology trees, and players can pilot mechs through the skies and across the land. So I named my project **XenoPowerMeter**. “Xeno” is the prefix from the Xenoblade series, and I don't need to explain what “PowerMeter” means. A literal translation might be “Xeno Power Meter,” but I prefer the English name. I chose it partly because I love the game, and partly because I hope my own life will gain the same kind of “freedom” that humans have in it.

For the project icon, I took the “X” directly from the Xenoblade Chronicles X game icon. This is just a personal graduation project, and the source code for the Android host app is open-sourced on GitHub. There's no commercial or profit-making use involved, so it probably doesn't count as copyright infringement... right?

After the hardware was assembled, the first real challenge was modifying the firmware. I wanted to change a few things, but for someone who had never studied anything like this, it felt as hard as reaching the sky. Just as I was stuck, a friend recommended OpenCode. Until then I had never used an AI agent. Like OpenClaw, I had heard of it but never tried it, and it turned out to be my gateway into using agents.

OpenCode felt fairly friendly, because it offered plenty of free models you could keep using, rather than giving new users just a tiny handful of tokens like other agents. I was using Mimo the whole time back then, and with Mimo's guidance I successfully modified the firmware and flashed it onto the hardware. That task was done.

## Meekly Riding a Donkey While Looking for a Horse
For the hardware, I only made a few small cosmetic changes. The bulk of what I had to do myself was the Android host app. Why did I get that idea? Simple: Power-Pico had a PC host app written with PySide6, but there was no mobile host app, so I decided to write one based on it. The mobile app kept the project name, “XenoPowerMeter,” and so began several months of vibe coding.

At this point I was still using the free Mimo model in OpenCode. I didn't really have a direction at first, so I took a rather wishful approach: I threw Power-Pico Client straight at the AI and asked it to write an Android version. Looking back, that was pretty reckless. Yet Mimo actually managed to produce a simple Android host app for me. The UI was extremely, extremely, extremely barebones, but the basic functions worked properly.

Around this time, ZCode happened to be giving away 100 million tokens of GLM-5.3 Flash on weekends. Waste not, want not, right? So I put Mimo to work on weekdays and went all-out on GLM on weekends. I wanted to save money, and this graduation project wasn't profitable anyway, so I never planned to buy a token plan for it.

## Stumbling into a Fateful Entanglement
Roughly in the first week, I iterated the app up to 1.2.0. Besides adding the now very popular floating bottom bar, I also adapted it for Xiaomi Hyper Island. Of course, I didn't add that out of thin air—I referenced another project called Nexio Schedule, which integrates Hyper Island, and grafted the feature onto my app. I never imagined at the time that this move would lead to such a fateful entanglement.

Nexio Schedule is a phone timetable app built on miuix. What I had been using before was Material Design plus Android Liquid Glass, and the difference was like night and day. At this point I hadn't thought of adopting miuix; my original plan was just to add a bunch of flashy-looking effects to the app, like liquid glass and progressive blur, and so on.

That idea still hadn't come to fruition by version 2.0, even though that release redid a lot of things. It did, however, settle several major design directions for the future, such as the basic page UI (including large-screen mode) and a new app icon. The icon originally used a mech from the Xenoblade Chronicles X cover; starting with 2.0, it became an anime-style icon (actually also AI-generated... I don't dislike AI itself; I just dislike low-quality AI output, and at least in my own opinion, this icon doesn't count as low quality, does it?). It hasn't changed since.

## The Hyper Aesthetic Rises Again
The last September release was 2.0.2, which added a “chart scaling” feature. By then the feature set was basically complete, so after releasing that version I moved on to other things. I didn't return until version 2.0.3 in November, when I added the liquid bottom bar and progressive blur. The arrangement was this: the liquid bottom bar used the Android Liquid Glass solution, while the progressive blur came from a component library called Glasmio that I stumbled upon. I really just couldn't get Android Liquid Glass's progressive blur to look right.

Halfway through the month, a fellow group member reminded me that I could integrate the miuix component library, so I started looking into it. miuix felt fairly easy to integrate—after all, it provides a detailed website showcasing its components, so I just needed to hand the files and the site to the AI. That month I also added support for Live Updates.

Toward the end of November, I wanted to add a quick-settings button to the home page so I could switch grid-chart-related settings directly from there instead of going back and forth to the settings page. That felt much more convenient. I thought of using miuix's GlassSecondaryPopup component, but that component had a bug: when a submenu folded back up, it returned to the wrong position and visibly flickered, which was pretty unpleasant.

Just then, someone in the group suggested I try Nexio UI, a modified fork of miuix—the component library used by Nexio Schedule. I had no idea at the time that the developers of the two projects were actually in the same small group as me; I only found out later when someone @-mentioned Haozz.

After confirming that Nexio UI really did have flashier components than miuix, along with the same liquid effect as Android Liquid Glass and the same kind of progressive blur as Glasmio, I decided to replace all three libraries with Nexio UI at once. Pretty bold, huh? Haha.

That decision had me burning tokens day and night for several days, and I didn't finish the new major version, 3.0.0, until early December. And now I'm still working on new versions—adapting to the new Nexio UI and building new features.

## Where Did It Come From, and Where Is It Going?
Obviously, as you can see, I haven't been treating XenoPowerMeter as something to slap together and brush off. At the very least, I hope it can really achieve what it's meant to do: let you pull it out of your pocket and measure data right away. I also hope this little gadget and its companion app keep getting easier and better to use.

As for where it goes from here, I don't know. If I did, I might not be writing this here. So let's leave it at that: I dedicate this project to my university life, and thank everyone who made it all the way here. See you around.
