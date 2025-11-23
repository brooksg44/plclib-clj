# plcLib for Clojure - Quick Start Guide

## Getting Started in 5 Minutes

### 1. Setup

Clone or navigate to the project:

```bash
cd /path/to/plclib-clj
lein repl
```

### 2. Your First PLC Program

At the REPL, try this simple example:

```clojure
(require '[plclib-clj.core :as plc])

;; Create some virtual I/O
(def start-button (atom 0))
(def stop-button (atom 0))
(def motor-output (atom 0))

;; Start the motor when button is pressed
(reset! start-button 1)

;; Read start button, latch motor on, reset with stop button
(plc/in @start-button)
(plc/latch motor-output stop-button)

;; Check motor state
@motor-output  ; => 1 (motor is running)

;; Press stop button
(reset! stop-button 1)
(plc/in @start-button)
(plc/latch motor-output stop-button)

@motor-output  ; => 0 (motor stopped)
```

### 3. Run the Examples

#### Logic Example

```clojure
(load-file "examples/logic_example.clj")
(examples.logic-example/-main)
```

This will show you AND, OR, XOR, and NOT operations with all input combinations.

#### Counter Example

```clojure
(load-file "examples/counter_example.clj")
(examples.counter-example/-main)
```

This demonstrates counting, clearing, and presetting a counter.

### 4. Common Patterns

#### Pattern 1: Simple Control Logic

```clojure
(require '[plclib-clj.core :as plc])

(defn control-loop [inputs outputs]
  ;; Read sensors
  (plc/in (:sensor-1 inputs))
  (plc/and-bit (:sensor-2 inputs))
  (plc/or-bit (:override-switch inputs))
  
  ;; Write to actuator
  (plc/out (:actuator outputs)))

;; Use it
(def io {:sensor-1 1 :sensor-2 1 :override-switch 0})
(def outputs {:actuator (atom 0)})

(control-loop io outputs)
@(:actuator outputs)  ; => 1
```

#### Pattern 2: Timer-Based Control

```clojure
(require '[plclib-clj.core :as plc]
         '[plclib-clj.timers :as tmr])

(def delay-timer (atom 0))
(def output (atom 0))

(defn delayed-start [trigger]
  ;; Start timer on trigger
  (plc/in trigger)
  (tmr/timer-on delay-timer 5000)  ; 5 second delay
  (plc/out output))

;; Trigger it
(delayed-start 1)
@output  ; => 0 (not enough time elapsed)

;; Wait 5+ seconds and check again
(Thread/sleep 5100)
(delayed-start 1)
@output  ; => 1 (timer complete)
```

#### Pattern 3: Counter-Based Control

```clojure
(require '[plclib-clj.core :as plc]
         '[plclib-clj.components :as cmp])

(def parts-counter (atom (cmp/make-counter 100)))
(def batch-done (atom 0))

(defn count-parts [pulse]
  ;; Count parts
  (plc/in pulse)
  (swap! parts-counter cmp/counter-count-up)
  
  ;; Check if batch complete
  (cmp/counter-upper-q @parts-counter)
  (plc/out batch-done))

;; Simulate counting parts
(dotimes [n 100]
  (count-parts 1)
  (count-parts 0))  ; Rising edge

@batch-done  ; => 1 (batch complete)
```

### 5. Build a Complete Control System

Here's a minimal but complete control system:

```clojure
(ns my-control-system
  (:require [plclib-clj.core :as plc]
            [plclib-clj.timers :as tmr]
            [plclib-clj.components :as cmp]))

;; Define I/O
(def io
  {:inputs {:start-btn (atom 0)
            :stop-btn (atom 0)
            :e-stop (atom 0)
            :part-sensor (atom 0)}
   :outputs {:conveyor (atom 0)
             :alarm (atom 0)}
   :timers {:debounce (atom 0)
            :alarm-delay (atom 0)}
   :counters {:parts (atom (cmp/make-counter 1000))}})

(defn scan-cycle [io]
  ;; Emergency stop has priority
  (plc/in @(get-in io [:inputs :e-stop]))
  (when (= 1 (plc/get-scan-value))
    (reset! (get-in io [:outputs :conveyor]) 0)
    (reset! (get-in io [:outputs :alarm]) 1)
    (swap! (get-in io [:counters :parts]) cmp/counter-clear))
  
  ;; Normal operation
  (when (= 0 @(get-in io [:inputs :e-stop]))
    ;; Start/Stop with debounce
    (plc/in @(get-in io [:inputs :start-btn]))
    (tmr/timer-on (get-in io [:timers :debounce]) 50)
    (plc/latch (get-in io [:outputs :conveyor])
               (get-in io [:inputs :stop-btn]))
    
    ;; Count parts
    (plc/in @(get-in io [:inputs :part-sensor]))
    (swap! (get-in io [:counters :parts]) cmp/counter-count-up)
    
    ;; Check if target reached
    (cmp/counter-upper-q @(get-in io [:counters :parts]))
    (tmr/timer-on (get-in io [:timers :alarm-delay]) 1000)
    (plc/out (get-in io [:outputs :alarm]))))

;; Main control loop
(defn run-control-loop [io]
  (while true
    (scan-cycle io)
    (Thread/sleep 10)))  ; 10ms scan time = 100 Hz

;; Start the system
;; (run-control-loop io)
```

### 6. Next Steps

- Read the full [README.md](README.md) for comprehensive API documentation
- Check [CONVERSION_NOTES.md](CONVERSION_NOTES.md) for detailed conversion information
- Explore the `examples/` directory for more examples
- Review the source code in `src/plclib_clj/` to understand internals

### 7. Common Gotchas

1. **Scan Value is Global**: Remember that `in`, `out`, and logic operations all work with a shared scan value. Chain operations carefully.

2. **Atoms for State**: Components like counters need to be wrapped in atoms and updated with `swap!`:
   ```clojure
   ;; Wrong
   (def ctr (cmp/make-counter 10))
   (cmp/counter-count-up ctr)  ; Returns new counter, doesn't update ctr
   
   ;; Right
   (def ctr (atom (cmp/make-counter 10)))
   (swap! ctr cmp/counter-count-up)  ; Updates the atom
   ```

3. **Timer State**: Timers need atoms to track their internal state:
   ```clojure
   ;; Each timer needs its own state atom
   (def timer1 (atom 0))
   (def timer2 (atom 0))
   ```

4. **Edge Detection**: For counters and pulse detection, you need both rising and falling edges:
   ```clojure
   ;; Simulate a pulse
   (plc/in 1)
   (swap! counter cmp/counter-count-up)
   (plc/in 0)  ; Return to 0 to enable next edge
   (swap! counter cmp/counter-count-up)
   ```

### 8. Performance Tips

- Keep scan cycles fast (< 100ms for responsive control)
- Use appropriate data structures (atoms for independent state, refs for coordinated updates)
- Consider using agents for async operations
- Profile your scan cycle if timing is critical

### 9. Testing Your Code

```clojure
;; Create mock I/O
(def mock-io
  {:sensor-1 1
   :sensor-2 0
   :output (atom 0)})

;; Test your logic
(plc/in (:sensor-1 mock-io))
(plc/and-bit (:sensor-2 mock-io))
(plc/out (:output mock-io))

;; Verify results
(assert (= 0 @(:output mock-io)))
```

Happy PLC programming in Clojure! 🎉
