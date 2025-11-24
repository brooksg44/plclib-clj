# plcLib for Clojure

A Clojure port of [plcLib](https://github.com/wditch/plcLib) - A Programmable Logic Controller (PLC) library for control systems programming.

## Overview

plcLib for Clojure provides PLC-style programming constructs in idiomatic Clojure. While the original plcLib was designed for Arduino hardware programming, this Clojure version offers a pure functional implementation suitable for:

- Software-based control systems
- Industrial automation simulations
- Testing and prototyping PLC logic
- Educational purposes
- Integration with JVM-based control systems

## Features

- **Visual Ladder Logic Editor**: GUI application for drawing ladder diagrams (NEW!)
- **Basic I/O Operations**: Read inputs, write outputs, with support for inverted logic
- **Boolean Logic**: AND, OR, XOR, NOT operations with scan value chaining
- **Timers**: On-delay, off-delay, pulse, and cycle timers
- **Counters**: Up/down counters with preset, clear, and Q outputs
- **Shift Registers**: 32-bit shift registers with left/right shifting
- **Stack Operations**: 32-bit software stack for complex logic
- **Pulse Detection**: Rising and falling edge detection
- **Latches**: Set-reset latches for memory retention
- **Comparisons**: Greater-than and less-than comparisons
- **Code Generation**: Export ladder diagrams to executable Clojure code

## Installation

Add to your `project.clj` dependencies:

```clojure
[plclib-clj "0.1.0"]
```

Or using deps.edn:

```clojure
{:deps {plclib-clj {:local/root "/path/to/plclib-clj"}}}
```

## Quick Start

### GUI Ladder Logic Editor

The easiest way to get started is with the visual ladder logic editor:

```bash
# Run the GUI editor
lein run -m plclib-clj.gui.core

# Or use the launcher script
./run_gui.sh
```

See [GUI_README.md](GUI_README.md) for complete documentation on using the ladder logic editor.

### Programmatic API

```clojure
(require '[plclib-clj.core :as plc])

;; Simple AND logic
(def output (atom 0))

(plc/in 1)           ; Read input value 1
(plc/and-bit 1)      ; AND with another value
(plc/out output)     ; Write to output

(println @output)    ; => 1
```

## Core Concepts

### Scan Value

Like the original plcLib, this library maintains a global "scan value" that flows through PLC operations. Each operation reads and/or modifies this scan value.

```clojure
(plc/in 1)           ; Sets scan value to 1
(plc/and-bit 0)      ; Sets scan value to (1 AND 0) = 0
(plc/get-scan-value) ; => 0
```

### I/O Abstraction

Since Clojure doesn't directly interface with hardware, I/O is abstracted to work with:

- **Atoms**: For mutable state
- **Refs**: For coordinated state changes
- **Functions**: For custom I/O handlers

```clojure
;; Using atoms
(def input-x0 (atom 1))
(def output-y0 (atom 0))

(plc/in @input-x0)
(plc/out output-y0)

;; Using functions
(plc/in (fn [] (read-hardware-pin 0)))
(plc/out (fn [val] (write-hardware-pin 3 val)))
```

## API Reference

### Input Functions

#### `(in input)`
Read an input value. Sets scan value to the input.
- `input` can be a value, atom, or function

```clojure
(plc/in 1)              ; Read literal value
(plc/in @my-atom)       ; Read from atom
(plc/in #(get-sensor))  ; Read from function
```

#### `(in-not input)`
Read an inverted input (0 becomes 1, 1 becomes 0).

#### `(in-analog input)`
Read an analog input value (typically 0-1023 range).

### Output Functions

#### `(out output)`
Write scan value to an output.

```clojure
(def led (atom 0))
(plc/in 1)
(plc/out led)  ; Sets led to 1
```

#### `(out-not output)`
Write inverted scan value to an output.

#### `(out-pwm output)`
Write PWM value (scan value scaled from 0-1023 to 0-255).

### Logic Functions

#### `(and-bit input)`
AND scan value with input.

```clojure
(plc/in 1)
(plc/and-bit 1)  ; scan value = 1
(plc/and-bit 0)  ; scan value = 0
```

#### `(or-bit input)`
OR scan value with input.

#### `(xor-bit input)`
XOR scan value with input.

#### `(and-not-bit input)`
AND scan value with NOT of input.

#### `(or-not-bit input)`
OR scan value with NOT of input.

### Comparison Functions

#### `(compare-gt input)`
Test if scan value > input. Sets scan value to 1 if true, 0 if false.

```clojure
(plc/in-analog 100)
(plc/compare-gt 50)  ; scan value = 1
```

#### `(compare-lt input)`
Test if scan value < input.

### Latch Functions

#### `(latch output reset)`
Set-reset latch. Self-latches by ORing with output, then ANDs with NOT of reset.

```clojure
(def motor (atom 0))
(def stop-button (atom 0))

(plc/in 1)                    ; Start signal
(plc/latch motor stop-button) ; Latch on, reset by stop
```

#### `(set-latch output)`
Set a latched output (OR with current output value).

#### `(reset-latch output)`
Reset/clear a latched output when scan value is 1.

## Timers

Require the timers namespace:

```clojure
(require '[plclib-clj.timers :as tmr])
```

### Timer Functions

All timers require an atom to track state and a period in milliseconds.

#### `(timer-on timer-state period)`
On-delay timer. Output goes high after input is continuously high for `period` ms.

```clojure
(def t1 (atom 0))
(plc/in 1)
(tmr/timer-on t1 1000)  ; After 1 second, scan value = 1
```

#### `(timer-off timer-state period)`
Off-delay timer. Output goes high immediately, then delays going low for `period` ms.

#### `(timer-pulse timer-state period)`
Pulse timer. Creates a fixed-width pulse of `period` ms duration.

#### `(timer-cycle timer1-state period1 timer2-state period2)`
Cycle timer. Creates repeating waveform with LOW period and HIGH period.

## Components

Require the components namespace:

```clojure
(require '[plclib-clj.components :as cmp])
```

### Counter

```clojure
;; Create counter that counts to 10
(def ctr (atom (cmp/make-counter 10)))

;; Count up on rising edge
(plc/in 1)
(swap! ctr cmp/counter-count-up)

;; Check if counter reached preset
(cmp/counter-upper-q @ctr)  ; Returns 1 when count = 10

;; Clear counter
(plc/in 1)
(swap! ctr cmp/counter-clear)

;; Get current count
(cmp/counter-count @ctr)
```

**Counter Functions:**
- `(make-counter preset-value)` - Create up counter
- `(make-counter preset-value direction)` - 0=up, 1=down
- `(counter-count-up counter)` - Increment on rising edge
- `(counter-count-down counter)` - Decrement on rising edge
- `(counter-clear counter)` - Reset to 0
- `(counter-preset counter)` - Set to preset value
- `(counter-upper-q counter)` - Returns 1 when at preset (up) or 0 (down)
- `(counter-lower-q counter)` - Returns 1 when at 0 (down) or preset (up)

### Shift Register

```clojure
(def sr (atom (cmp/make-shift-register)))

;; Set input bit
(plc/in 1)
(swap! sr cmp/shift-input-bit)

;; Shift left on rising edge
(plc/in 1)
(swap! sr cmp/shift-left)

;; Read bit at position
(cmp/shift-bit-value @sr 0)
```

### Stack

```clojure
(def stk (atom (cmp/make-stack)))

;; Push scan value onto stack
(plc/in 1)
(swap! stk cmp/stack-push)

;; Pop value from stack
(swap! stk cmp/stack-pop)

;; OR/AND with stack top
(swap! stk cmp/stack-or-block)
(swap! stk cmp/stack-and-block)
```

### Pulse Detection

```clojure
(def pulse (atom (cmp/make-pulse)))

;; Read input and detect edges
(plc/in @input-signal)
(swap! pulse cmp/pulse-in-clock)

;; Check for rising edge
(cmp/pulse-rising @pulse)  ; Returns 1 on rising edge

;; Check for falling edge
(cmp/pulse-falling @pulse)  ; Returns 1 on falling edge
```

## Examples

See the `examples/` directory for complete working examples:

- `logic_example.clj` - Basic AND, OR, XOR, NOT operations
- `counter_example.clj` - Counter with debouncing and presets
- `timers_example.clj` - All four timer types (on-delay, off-delay, pulse, cycle)

### Running Examples

**Interactive Menu:**
```bash
clojure -M run_examples.clj
```

**Run Specific Example:**
```bash
clojure -M run_examples.clj 1  # Logic example
clojure -M run_examples.clj 2  # Counter example
clojure -M run_examples.clj 3  # Timers example
```

**From REPL:**
```clojure
(load-file "examples/logic_example.clj")
(examples.logic-example/-main)
```

### Basic Logic Example

```clojure
(require '[plclib-clj.core :as plc])

(defn scan-cycle [x0 x1]
  (let [y0 (atom 0)
        y1 (atom 0)
        y2 (atom 0)]
    
    ;; AND operation
    (plc/in x0)
    (plc/and-bit x1)
    (plc/out y0)
    
    ;; OR operation
    (plc/in x0)
    (plc/or-bit x1)
    (plc/out y1)
    
    ;; XOR operation
    (plc/in x0)
    (plc/xor-bit x1)
    (plc/out y2)
    
    {:and @y0 :or @y1 :xor @y2}))

(scan-cycle 1 1)  ; => {:and 1, :or 1, :xor 0}
```

### Timer Example

```clojure
(require '[plclib-clj.core :as plc]
         '[plclib-clj.timers :as tmr])

(def timer-state (atom 0))
(def output (atom 0))

(defn control-loop []
  (let [start-button (read-button)]
    (plc/in start-button)
    (tmr/timer-on timer-state 3000)  ; 3 second delay
    (plc/out output)))

;; Run in loop
(while true
  (control-loop)
  (Thread/sleep 10))
```

## Differences from Original plcLib

### Key Differences

1. **Hardware Abstraction**: No direct Arduino pin access. Use atoms, refs, or functions for I/O.

2. **Functional Style**: Components return new immutable values rather than mutating state in-place.

3. **Explicit State Management**: Timer and component state must be explicitly managed with atoms.

4. **Threading Model**: No built-in scan loop - you implement your own control loop.

5. **No Serial Monitor**: The serial monitoring features from the Arduino version are not included.

### Migration from C++ to Clojure

**C++ Arduino:**
```cpp
Counter ctr(10);

void loop() {
  in(X0);
  ctr.countUp();
  ctr.upperQ();
  out(Y0);
}
```

**Clojure:**
```clojure
(def ctr (atom (cmp/make-counter 10)))

(defn scan-loop []
  (plc/in @x0)
  (swap! ctr cmp/counter-count-up)
  (cmp/counter-upper-q @ctr)
  (plc/out y0))
```

## Project Structure

```
plclib-clj/
├── src/
│   └── plclib_clj/
│       ├── core.clj        # Core I/O and logic functions
│       ├── timers.clj      # Timer implementations
│       ├── components.clj  # Counter, Shift, Stack, Pulse
│       └── gui/            # Ladder logic editor GUI
│           ├── core.clj          # Main application
│           ├── canvas.clj        # Drawing canvas
│           ├── elements.clj      # Element rendering
│           ├── toolbar.clj       # Element toolbar
│           ├── properties.clj    # Properties panel
│           ├── codegen.clj       # Code generation
│           └── state.clj         # Application state
├── examples/
│   ├── logic_example.clj
│   ├── counter_example.clj
│   └── example_ladder.edn  # Example ladder diagram
├── README.md
├── GUI_README.md           # GUI documentation
└── run_gui.sh              # GUI launcher script
```

## Testing

Run tests with:

```bash
lein test
```

## License

This is a port of the original plcLib, which is licensed under GPL v3.

Original plcLib: https://github.com/wditch/plcLib  
Original Author: W. Ditch

This Clojure port maintains the GPL v3 license.

## Contributing

Contributions are welcome! Please ensure:
- Code follows Clojure style conventions
- All functions have docstrings
- Examples are updated if API changes
- Tests pass

## Resources

- [Original plcLib Documentation](https://github.com/wditch/plcLib/wiki)
- [PLC Programming Concepts](https://en.wikipedia.org/wiki/Programmable_logic_controller)
- [Ladder Logic Tutorial](https://www.plcacademy.com/ladder-logic-tutorial/)

## Acknowledgments

This project is a Clojure port of the excellent plcLib Arduino library by W. Ditch. All core PLC concepts and logic are derived from the original work.
