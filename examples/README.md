# plcLib Examples

This directory contains working examples demonstrating the plcLib for Clojure library.

## Available Examples

1. **Logic Example** (`logic_example.clj`)
   - Demonstrates AND, OR, XOR, NOT operations
   - Shows basic I/O and logic chaining
   - Fast execution (< 1 second)

2. **Counter Example** (`counter_example.clj`)
   - Up counter with rising edge detection
   - Counter clear and preset operations
   - Shows counter Q outputs
   - Takes ~3 seconds to run

3. **Timers Example** (`timers_example.clj`)
   - All four timer types: on-delay, off-delay, pulse, cycle
   - Real-time delays and timing demonstrations
   - Takes ~15 seconds to run

## Running Examples

### Option 1: Interactive Menu

From the project root:
```bash
clojure -M run_examples.clj
```

This displays an interactive menu where you can select which example to run.

### Option 2: Direct Execution

Run a specific example by number:
```bash
clojure -M run_examples.clj 1  # Logic example
clojure -M run_examples.clj 2  # Counter example
clojure -M run_examples.clj 3  # Timers example
```

### Option 3: From REPL

```clojure
;; Start REPL
clojure

;; Load and run an example
(load-file "examples/logic_example.clj")
(examples.logic-example/-main)

;; Or load another
(load-file "examples/counter_example.clj")
(examples.counter-example/-main)

;; Or the timers
(load-file "examples/timers_example.clj")
(examples.timers-example/-main)
```

## Example Details

### Logic Example
Tests all four input combinations (0,0), (0,1), (1,0), (1,1) and shows:
- AND: Only high when both inputs high
- OR: High when either input high
- XOR: High when exactly one input high
- NOT: Inverted input

### Counter Example
Demonstrates:
- Counting from 0 to 10 with pulse inputs
- Lower Q output (active when count = 0)
- Upper Q output (active when count reaches preset)
- Clear operation (reset to 0)
- Preset operation (set to maximum)

### Timers Example
Shows four timer types:
- **Timer ON**: Delays output turning ON by 2 seconds
- **Timer OFF**: Output ON immediately, delays turning OFF by 1.5 seconds
- **Timer PULSE**: Creates fixed 1-second pulse when triggered
- **Timer CYCLE**: Repeating waveform (500ms LOW, 800ms HIGH)

## Learning Path

Recommended order for learning:
1. Start with **Logic Example** - understand basic operations
2. Then **Counter Example** - see stateful components
3. Finally **Timers Example** - understand timing and delays

## Troubleshooting

**Examples run but show errors?**
- Make sure you're in the `plclib-clj` directory
- Check that all source files are present in `src/plclib_clj/`

**Want to modify an example?**
- Edit the `.clj` files in this directory
- Changes take effect immediately on next run
- No compilation needed!

## Creating Your Own Examples

Use the existing examples as templates:
1. Create a new `.clj` file in the `examples/` directory
2. Define a namespace and require plclib modules
3. Create a `-main` function
4. Add your PLC logic
5. Run with `(load-file "examples/your_example.clj")`
