(ns examples.counter-example
  "Up Counter example - port of CountUp.ino

   This example counts 10 pulses with switch debouncing.

   In the original Arduino version:
   - Count input on X0 (pin A0)
   - Clear input on X1 (pin A1)
   - Preset input on X2 (pin A2)
   - Lower Q output on Y0 (pin 3) - LED on when counter at 0
   - Upper Q output on Y1 (pin 5) - LED on when counter reaches preset

   In this Clojure version:
   - We simulate the inputs and outputs with atoms
   - We demonstrate counter operations over multiple scan cycles"
  (:require [plclib-clj.core :as plc]
            [plclib-clj.timers :as tmr]
            [plclib-clj.components :as cmp]))

(defn setup-plc
  "Initialize I/O and counter"
  []
  {:inputs {:X0 (atom 0) :X1 (atom 0) :X2 (atom 0)}
   :outputs {:Y0 (atom 0) :Y1 (atom 0)}
   :counter (atom (cmp/make-counter 10 0))  ; Count to 10, starting at 0
   :timer0 (atom 0)})  ; Timer for debouncing

(defn scan-cycle
  "Execute one PLC scan cycle"
  [state]
  (let [{:keys [inputs outputs counter timer0]} state]
    ;; Count input - read and apply to counter
    (plc/in @(:X0 inputs))
    (swap! counter cmp/counter-count-up)

    ;; Clear input
    (plc/in @(:X1 inputs))
    (swap! counter cmp/counter-clear)

    ;; Preset input
    (plc/in @(:X2 inputs))
    (swap! counter cmp/counter-preset)

    ;; Display lower Q (active when count = 0)
    (cmp/counter-lower-q @counter)
    (plc/out (:Y0 outputs))

    ;; Display upper Q (active when count reaches preset)
    (cmp/counter-upper-q @counter)
    (plc/out (:Y1 outputs))

    state))

(defn print-state
  "Print the current state"
  [state description]
  (let [{:keys [inputs outputs counter]} state]
    (println (str "\n" description))
    (println "Count:" (cmp/counter-count @counter)
             "/" (cmp/counter-preset-value @counter))
    (println "Inputs: X0=" @(:X0 inputs)
             " X1=" @(:X1 inputs)
             " X2=" @(:X2 inputs))
    (println "Outputs: Y0(LowerQ)=" @(:Y0 outputs)
             " Y1(UpperQ)=" @(:Y1 outputs))))

(defn pulse-input
  "Simulate a pulse on an input (rising edge then falling edge)"
  [input-atom state]
  ;; Rising edge
  (reset! input-atom 1)
  (scan-cycle state)
  ;; Falling edge - counter increments on rising edge
  (reset! input-atom 0)
  (scan-cycle state))

(defn -main
  "Run the counter example"
  []
  (println "=== PLC Counter Example ===")
  (println "Counting up to 10 with debouncing")

  (let [state (setup-plc)]
    ;; Initial state
    (scan-cycle state)
    (print-state state "Initial state (count should be 0, LowerQ=1)")

    ;; Count up 5 times
    (println "\n--- Counting up 5 times ---")
    (dotimes [i 5]
      (pulse-input (:X0 (:inputs state)) state)
      (print-state state (str "After pulse " (inc i))))

    ;; Count up 5 more times to reach preset
    (println "\n--- Counting 5 more times to reach preset (10) ---")
    (dotimes [i 5]
      (pulse-input (:X0 (:inputs state)) state)
      (print-state state (str "After pulse " (+ i 6))))

    ;; Try to count beyond preset (should not increment)
    (println "\n--- Trying to count beyond preset ---")
    (pulse-input (:X0 (:inputs state)) state)
    (print-state state "After attempting to count beyond preset")

    ;; Clear the counter
    (println "\n--- Clearing counter ---")
    (reset! (:X1 (:inputs state)) 1)
    (scan-cycle state)
    (print-state state "After clear signal")
    (reset! (:X1 (:inputs state)) 0)

    ;; Preset the counter
    (println "\n--- Presetting counter to maximum ---")
    (reset! (:X2 (:inputs state)) 1)
    (scan-cycle state)
    (print-state state "After preset signal")
    (reset! (:X2 (:inputs state)) 0)))

;; Run the example if this file is executed
(comment
  (-main))
