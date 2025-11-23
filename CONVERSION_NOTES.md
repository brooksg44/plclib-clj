# plcLib C++ to Clojure Conversion Notes

## Summary

Successfully converted the plcLib Arduino/C++ library (version 1.4.0) to idiomatic Clojure. The conversion maintains the core PLC programming concepts while adapting to Clojure's functional paradigm.

## Files Converted

### Original C++ Files
- `plcLib.h` - Header file with function declarations and class definitions
- `plcLib.cpp` - Implementation file (~1100 lines)

### New Clojure Files
- `src/plclib_clj/core.clj` - Core I/O and logic functions
- `src/plclib_clj/timers.clj` - Timer implementations
- `src/plclib_clj/components.clj` - Counter, Shift, Stack, Pulse components
- `examples/logic_example.clj` - Logic operations example
- `examples/counter_example.clj` - Counter with debouncing example
- `README.md` - Comprehensive documentation

## Feature Mapping

### Core Functions (plclib_clj.core)

| C++ Function | Clojure Function | Notes |
|--------------|------------------|-------|
| `in(pin)` | `(in input)` | Accepts values, atoms, or functions |
| `inNot(pin)` | `(in-not input)` | Inverted input |
| `inAnalog(pin)` | `(in-analog input)` | Analog input (0-1023) |
| `out(pin)` | `(out output)` | Writes to atoms, refs, or functions |
| `outNot(pin)` | `(out-not output)` | Inverted output |
| `outPWM(pin)` | `(out-pwm output)` | PWM output with scaling |
| `andBit(input)` | `(and-bit input)` | Bitwise AND with scan value |
| `andNotBit(input)` | `(and-not-bit input)` | AND with inverted input |
| `orBit(input)` | `(or-bit input)` | Bitwise OR with scan value |
| `orNotBit(input)` | `(or-not-bit input)` | OR with inverted input |
| `xorBit(input)` | `(xor-bit input)` | Bitwise XOR with scan value |
| `compareGT(input)` | `(compare-gt input)` | Greater-than comparison |
| `compareLT(input)` | `(compare-lt input)` | Less-than comparison |
| `latch(output, reset)` | `(latch output reset)` | Set-reset latch |
| `set(output)` | `(set-latch output)` | Set latched output |
| `reset(output)` | `(reset-latch output)` | Reset latched output |

### Timer Functions (plclib_clj.timers)

| C++ Function | Clojure Function | Notes |
|--------------|------------------|-------|
| `timerOn(state, period)` | `(timer-on state period)` | On-delay timer |
| `timerOff(state, period)` | `(timer-off state period)` | Off-delay timer |
| `timerPulse(state, period)` | `(timer-pulse state period)` | Fixed-width pulse timer |
| `timerCycle(s1, p1, s2, p2)` | `(timer-cycle s1 p1 s2 p2)` | Cycle/waveform timer |

### Counter Component (plclib_clj.components)

| C++ Class/Method | Clojure Function | Notes |
|------------------|------------------|-------|
| `Counter(pv)` | `(make-counter pv)` | Constructor - up counter |
| `Counter(pv, dir)` | `(make-counter pv dir)` | Constructor with direction |
| `counter.countUp()` | `(counter-count-up ctr)` | Count up method |
| `counter.countDown()` | `(counter-count-down ctr)` | Count down method |
| `counter.clear()` | `(counter-clear ctr)` | Clear counter |
| `counter.preset()` | `(counter-preset ctr)` | Preset to max value |
| `counter.upperQ()` | `(counter-upper-q ctr)` | Upper Q output |
| `counter.lowerQ()` | `(counter-lower-q ctr)` | Lower Q output |
| `counter.count()` | `(counter-count ctr)` | Get current count |
| `counter.presetValue()` | `(counter-preset-value ctr)` | Get preset value |

### Shift Register Component

| C++ Class/Method | Clojure Function | Notes |
|------------------|------------------|-------|
| `Shift()` | `(make-shift-register)` | Constructor with 0 |
| `Shift(value)` | `(make-shift-register val)` | Constructor with initial value |
| `shift.bitValue(n)` | `(shift-bit-value sr n)` | Read bit at position |
| `shift.value()` | `(shift-value sr)` | Get register value |
| `shift.reset()` | `(shift-reset sr)` | Reset to 0 |
| `shift.inputBit()` | `(shift-input-bit sr)` | Set input bit |
| `shift.shiftLeft()` | `(shift-left sr)` | Shift left |
| `shift.shiftRight()` | `(shift-right sr)` | Shift right |

### Stack Component

| C++ Class/Method | Clojure Function | Notes |
|------------------|------------------|-------|
| `Stack()` | `(make-stack)` | Constructor |
| `stack.push()` | `(stack-push stk)` | Push scan value |
| `stack.pop()` | `(stack-pop stk)` | Pop to scan value |
| `stack.orBlock()` | `(stack-or-block stk)` | OR with stack top |
| `stack.andBlock()` | `(stack-and-block stk)` | AND with stack top |

### Pulse Detection Component

| C++ Class/Method | Clojure Function | Notes |
|------------------|------------------|-------|
| `Pulse()` | `(make-pulse)` | Constructor |
| `pulse.inClock()` | `(pulse-in-clock p)` | Read and detect edges |
| `pulse.rising()` | `(pulse-rising p)` | Check rising edge |
| `pulse.falling()` | `(pulse-falling p)` | Check falling edge |

## Key Design Decisions

### 1. Scan Value Management
- **C++**: Global `scanValue` variable
- **Clojure**: Dynamic var `*scan-value*` as an atom
- Allows for thread-local binding if needed

### 2. State Management
- **C++**: Mutable class members
- **Clojure**: Immutable records returned from functions
- Users wrap components in atoms: `(atom (make-counter 10))`
- Update with: `(swap! ctr counter-count-up)`

### 3. I/O Abstraction
- **C++**: Direct pin access via Arduino functions
- **Clojure**: Polymorphic - accepts atoms, refs, or functions
- Enables testing without hardware
- Easy integration with various I/O systems

### 4. Timing
- **C++**: `millis()` from Arduino
- **Clojure**: `(System/currentTimeMillis)`
- Same millisecond precision

### 5. Edge Detection
- Both implementations use the same logic
- Clojure uses record fields instead of class members
- Same behavior for rising/falling edge detection

## Not Implemented

The following features from the original plcLib were not ported:

1. **Serial Monitor**: Arduino-specific debugging via serial port
   - Functions: `serialMonitor()`, `pinStatusUpdate()`
   - Not needed in Clojure environment

2. **Pin Definitions**: Arduino-specific pin mappings
   - Constants: X0-X7, Y0-Y7, DIRA, DIRB, etc.
   - Users define their own I/O mappings

3. **setupPLC()**: Arduino pin initialization
   - Users implement their own initialization

## Testing Strategy

The implementation includes working examples that demonstrate:

1. **Logic Operations**: AND, OR, XOR, NOT
2. **Counter Operations**: Counting, clearing, presetting
3. **Timer Usage**: Debouncing with timers

To run examples:
```bash
cd plclib-clj
lein repl
```

Then in the REPL:
```clojure
(load-file "examples/logic_example.clj")
(examples.logic-example/-main)

(load-file "examples/counter_example.clj")
(examples.counter-example/-main)
```

## Performance Considerations

- Scan value access: O(1) atom dereference
- Component updates: Create new immutable record (cheap in Clojure)
- Timer operations: Single system call
- Overall: Suitable for control loops with 10-100ms cycle times

## Future Enhancements

Possible additions for future versions:

1. **Async Timers**: Integration with core.async
2. **State Machines**: Higher-level abstractions for sequential control
3. **Datalog Integration**: For complex logic rules
4. **Web Interface**: Real-time monitoring dashboard
5. **Hardware Integration**: Specific adapters for GPIO libraries
6. **Simulation Mode**: Complete PLC simulation environment

## Compatibility

- Clojure: 1.11.1+
- Java: 8+
- No external dependencies beyond Clojure core

## License

Maintains GPL v3 license from original plcLib project.
