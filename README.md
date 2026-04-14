# Game of the Generals — *Salpakan* (Java Swing)

> A modern, cinematic digital take on the Filipino classic — built with handcrafted UI, hidden-information gameplay, and personality-driven AI.

---

## ✨ Overview

This project recreates **Game of the Generals (Salpakan)** as a desktop strategy game in **Java 17 + Swing**.  
It preserves the core tension of the board game: imperfect information, bluffing, memory, and mind games.

The UI is styled with a colonial-wood aesthetic, animated challenge reveals, ambient audio, and thematic overlays designed to make each match feel dramatic and readable.

---

## 🎖 Core Gameplay

- 9×8 board with hidden enemy ranks
- Setup phase with drag-and-drop deployment
- Challenge resolution with rank reveal
- Full Spy / Private / Flag interactions
- Victory by:
  1. Capturing enemy Flag
  2. Successful Flag march to opponent back row

---

## 🤖 AI Difficulty Personalities

This game uses behavior-based AI archetypes instead of simple stat scaling:

- **Cadet** — balanced fundamentals, beginner-friendly
- **Commander** — blitzkrieg pressure, spearhead momentum
- **General** — defensive “Puppet Master,” trap and counter logic
- **Traitor** — omniscient villain AI with ruthless tactical play

---

## 🧭 In-Game UX Features

- Cinematic difficulty intro banner (Souls-like reveal)
- Persistent turn/status card (including challenge-state clarity)
- Difficulty-themed AI hidden-piece marker colors
- Difficulty-themed AI challenge card colors
- Interactive tutorial with setup-phase guide

---

## 🛠 Tech Stack

- **Language:** Java 17
- **UI:** Swing
- **Look & Feel:** FlatLaf
- **Build Tool:** Maven
- **Audio:** `javax.sound.sampled`

---

## ▶ Run (Quick Start)

### Option A — Run packaged JAR

```bash
java -jar GOG.jar
```

### Option B — Build then run

```bash
mvn -q -DskipTests package
java -jar target/game-of-generals-1.0.0.jar
```

### Option C — Run tests

```bash
mvn -q test
```

---

## 📦 Portable Package

A portable archive is available:

- `GOG-portable.zip`

It includes the files needed to run/build on another machine:

- `pom.xml`
- `src/main/java/**`
- `src/main/resources/**`
- `GOG.jar`

---

## 📁 Project Structure

```text
src/main/java/com/gotg/
  ai/            # AI strategies + knowledge model
  audio/         # SFX + ambient manager
  data/          # constants, formations, settings
  game/          # rules engine, board state, controller
  ui/            # screens, components, themes, animation
  main/          # app bootstrap

src/main/resources/
  fonts/
  sounds/
```

---

## ❤️ Reflection

See [`REFLECTION.md`](REFLECTION.md) for the full development story and design philosophy behind this project.
