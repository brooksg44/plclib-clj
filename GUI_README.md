# plclib-clj Ladder Logic Editor

A graphical ladder logic editor for creating PLC programs using the plclib-clj library.

## Features

- **Visual Ladder Logic Editor**: Draw ladder diagrams using drag-and-drop interface
- **Complete Element Library**: Contacts, coils, timers, counters, comparisons, and more
- **Properties Panel**: Edit element properties (variables, timing, presets)
- **Code Generation**: Export ladder diagrams to executable Clojure code
- **Save/Load**: Save diagrams in EDN format for later editing
- **Grid-based Canvas**: Snap-to-grid for clean, organized diagrams

## Installation

The GUI is included with plclib-clj. Make sure you have JavaFX installed:

```bash
# For macOS with Homebrew
brew install --cask temurin

# Or download from https://www.azul.com/downloads/?package=jdk-fx
```

## Running the Editor

### From Command Line

```bash
# Start the GUI
lein run -m plclib-clj.gui.core

# Or with the gui profile
lein with-profile gui run
```

### From REPL

```clojure
(require '[plclib-clj.gui.core :as gui])

;; Start the editor
(gui/start!)

;; Stop the editor
(gui/stop!)
```

## Usage Guide

### Creating a New Ladder Diagram

1. **Select a Tool**: Click a toolbar button to select an element type
   - **Tools**: Select, Delete
   - **Contacts**: NO (Normally Open), NC (Normally Closed)
   - **Coils**: Output, NOT, Set, Reset
   - **Timers**: TON, TOF, TP, TC
   - **Special**: Counter, Latch, Comparisons
   - **Wire**: Horizontal/Vertical lines

2. **Place Elements**: Click on the canvas grid to place the selected element

3. **Edit Properties**: Click on an element to select it, then edit properties in the right panel
   - Variable name
   - Timer delay (for timers)
   - Counter preset (for counters)
   - Compare value (for comparisons)

4. **Connect Elements**: Use horizontal and vertical lines to connect elements

### Example: Start-Stop Motor Circuit

1. Click "NO" (Normally Open contact)
2. Click grid position [1, 0] to place start button
3. Click "Coil" button
4. Click grid position [18, 0] to place motor output
5. Select the start contact, edit properties, set variable to "start-button"
6. Select the coil, edit properties, set variable to "motor"
7. Add more rungs for stop button and latching logic

### Keyboard Shortcuts

- **Ctrl+N**: New diagram
- **Ctrl+O**: Open diagram
- **Ctrl+S**: Save diagram
- **Ctrl+Shift+S**: Save As
- **Ctrl+E**: Export code
- **Ctrl+Q**: Quit
- **Ctrl++**: Zoom in
- **Ctrl+-**: Zoom out
- **Ctrl+0**: Reset zoom

## File Menu

### New
Create a new empty ladder diagram.

### Open
Load a previously saved ladder diagram (.edn file).

### Save / Save As
Save the current diagram to an EDN file.

### Export Code
Generate Clojure code from the ladder diagram. The generated code includes:
- I/O definitions (inputs/outputs as atoms)
- Timer state declarations
- scan-cycle function with ladder logic
- Main run loop

Example generated code:
```clojure
(ns my-ladder
  (:require [plclib-clj.core :as plc]
            [plclib-clj.timers :as tmr]))

(def inputs {:start-button (atom 0)
             :stop-button (atom 0)})

(def outputs {:motor (atom 0)})

(defn scan-cycle []
  ;; Rung 0
  (plc/in @(:start-button inputs))
  (plc/out (:motor outputs)))
```

## Edit Menu

### Clear Diagram
Remove all elements from the canvas.

### Show Grid
Toggle grid visibility.

## View Menu

### Zoom In/Out/Reset
Adjust the canvas zoom level.

## Example Diagrams

An example ladder diagram is included at `examples/example_ladder.edn`. Open it to see:
- Start-stop motor control with latching
- Sensor inputs with timer
- Counter-based batch control

## Ladder Logic Elements

### Contacts
- **NO (Normally Open)**: Passes power when variable is 1
- **NC (Normally Closed)**: Passes power when variable is 0

### Coils
- **Output**: Writes scan value to output
- **NOT**: Writes inverted scan value
- **Set**: Latches output to 1
- **Reset**: Resets output to 0

### Timers
- **TON (On-Delay)**: Output true after delay
- **TOF (Off-Delay)**: Output stays true for delay after input goes false
- **TP (Pulse)**: Creates fixed-width pulse
- **TC (Cycle)**: Repeating on/off cycle

### Special Elements
- **Counter**: Up/down counter with preset
- **SR Latch**: Set-reset latch
- **> / <**: Greater-than / Less-than comparison

### Wiring
- **Horizontal Line**: Connect elements horizontally
- **Vertical Line**: Connect elements vertically

## Tips

1. **Organize by Rungs**: Each horizontal row represents a ladder rung
2. **Left to Right**: Logic flows from left power rail to right
3. **Name Variables**: Give meaningful names to inputs/outputs
4. **Test Generated Code**: Export and test code with mock I/O before deployment
5. **Save Often**: Use Ctrl+S frequently to avoid losing work

## Troubleshooting

### JavaFX Not Found
Make sure you have JavaFX installed. The project uses JavaFX 17. If you get class not found errors:
```bash
# Install a JDK with JavaFX included
brew install --cask zulu
```

### Canvas Not Updating
The canvas re-renders on state changes. If elements don't appear:
1. Try clicking "Select" mode then back to your desired element
2. Check the status bar for error messages

### Export Code Issues
If generated code has errors:
1. Ensure all elements have variable names
2. Check timer delays and counter presets are valid numbers
3. Review the generated code and adjust manually if needed

## Development

### Project Structure
```
src/plclib_clj/gui/
├── core.clj          # Main application entry point
├── state.clj         # Application state management
├── canvas.clj        # Drawing canvas with rendering
├── elements.clj      # Ladder element definitions
├── toolbar.clj       # Element selection toolbar
├── properties.clj    # Properties editing panel
└── codegen.clj       # Code generation and file I/O
```

### Adding New Elements

To add a new ladder element type:

1. Add element type to `state.clj`:
   ```clojure
   (def element-types
     #{:no-contact :nc-contact ... :your-new-element})
   ```

2. Add rendering function to `elements.clj`:
   ```clojure
   (defn draw-your-element [gc x y size selected?]
     ;; Drawing code here
     )
   ```

3. Add to toolbar in `toolbar.clj`
4. Add code generation in `codegen.clj`

## License

This GUI is part of plclib-clj and maintains the GPL v3 license.

## Acknowledgments

Inspired by [ArduinoLadder](https://github.com/cpipero/ArduinoLadder), this Clojure implementation brings ladder logic programming to the JVM with a modern functional approach.
