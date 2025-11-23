(ns examples.timers-example
  "Timer functions example - demonstrates all four timer types
   
   This example shows:
   - timer-on: On-delay timer (delays turning on)
   - timer-off: Off-delay timer (delays turning off)
   - timer-pulse: One-shot pulse timer
   - timer-cycle: Repeating cycle timer
   
   Timers are commonly used for:
   - Debouncing switches
   - Delayed start/stop operations
   - Creating pulses and waveforms
   - Time-based sequencing"
  (:require [plclib-clj.core :as plc]
            [plclib-clj.timers :as tmr]))

(defn setup-plc
  "Initialize I/O and timer states"
  []
  {:inputs {:start-btn (atom 0)
            :stop-btn (atom 0)
            :trigger (atom 0)}
   :outputs {:on-delay-out (atom 0)
             :off-delay-out (atom 0)
             :pulse-out (atom 0)
             :cycle-out (atom 0)}
   :timers {:on-delay (atom 0)
            :off-delay (atom 0)
            :pulse (atom 0)
            :cycle-low (atom 0)
            :cycle-high (atom 0)}})

(defn scan-timer-on
  "Scan cycle for timer-on test only"
  [state]
  (let [{:keys [inputs outputs timers]} state]
    (plc/in @(:start-btn inputs))
    (tmr/timer-on (:on-delay timers) 2000)
    (plc/out (:on-delay-out outputs))
    state))

(defn scan-timer-off
  "Scan cycle for timer-off test only"
  [state]
  (let [{:keys [inputs outputs timers]} state]
    (plc/in @(:start-btn inputs))
    (tmr/timer-off (:off-delay timers) 1500)
    (plc/out (:off-delay-out outputs))
    state))

(defn scan-timer-pulse
  "Scan cycle for timer-pulse test only"
  [state]
  (let [{:keys [inputs outputs timers]} state]
    (plc/in @(:trigger inputs))
    (tmr/timer-pulse (:pulse timers) 1000)
    (plc/out (:pulse-out outputs))
    state))

(defn scan-timer-cycle
  "Scan cycle for timer-cycle test only"
  [state]
  (let [{:keys [inputs outputs timers]} state]
    (plc/in @(:start-btn inputs))
    (tmr/timer-cycle (:cycle-low timers) 500
                     (:cycle-high timers) 800)
    (plc/out (:cycle-out outputs))
    state))

(defn print-state
  "Print the current timer states"
  [state elapsed description]
  (let [{:keys [inputs outputs]} state]
    (println (format "\n%s (%.1fs elapsed)" description (/ elapsed 1000.0)))
    (println (format "Inputs:  start=%d trigger=%d"
                     @(:start-btn inputs)
                     @(:trigger inputs)))
    (println (format "Outputs: on-delay=%d off-delay=%d pulse=%d cycle=%d"
                     @(:on-delay-out outputs)
                     @(:off-delay-out outputs)
                     @(:pulse-out outputs)
                     @(:cycle-out outputs)))))


(defn -main
  "Run the timers example"
  []
  (println "=== PLC Timers Example ===")
  (println "Demonstrating all four timer types\n")
  
  ;; Test 1: Timer ON (on-delay)
  (println "\n--- TEST 1: Timer ON (on-delay) ---")
  (println "Press start button, output delays 2 seconds before turning on")
  (let [state (setup-plc)]
    (reset! (:start-btn (:inputs state)) 1)
    
    ;; Sample at specific times
    (doseq [t [0 500 1000 1500 2000 2500]]
      (Thread/sleep (if (zero? t) 0 500))
      (scan-timer-on state)
      (print-state state t "Monitoring"))
    
    (reset! (:start-btn (:inputs state)) 0)
    (scan-timer-on state)
    (println "\n  --> Timer output turned ON after 2 seconds!"))
  
  ;; Test 2: Timer OFF (off-delay)
  (println "\n\n--- TEST 2: Timer OFF (off-delay) ---")
  (println "Output turns on immediately, stays on 1.5s after release")
  (let [state (setup-plc)]
    (reset! (:start-btn (:inputs state)) 1)
    (scan-timer-off state)
    (print-state state 0 "Start pressed")
    
    (Thread/sleep 300)
    (reset! (:start-btn (:inputs state)) 0)
    (scan-timer-off state)
    (print-state state 0 "Start released (off-delay starts)")
    
    ;; Monitor at 500ms, 1000ms, 1500ms, 2000ms after release
    (doseq [t [500 1000 1500 2000]]
      (Thread/sleep 500)
      (scan-timer-off state)
      (print-state state t (str t "ms after release")))
    
    (println "\n  --> Output stayed ON for 1.5s after button release!"))
  
  ;; Test 3: Timer PULSE (one-shot pulse)
  (println "\n\n--- TEST 3: Timer PULSE (one-shot) ---")
  (println "Trigger creates a 1-second pulse")
  (let [state (setup-plc)]
    (reset! (:trigger (:inputs state)) 1)
    (scan-timer-pulse state)
    (print-state state 0 "Triggered")
    
    (Thread/sleep 300)
    (reset! (:trigger (:inputs state)) 0)
    (scan-timer-pulse state)
    (print-state state 300 "Released")
    
    (Thread/sleep 400)
    (scan-timer-pulse state)
    (print-state state 700 "Still pulsing")
    
    (Thread/sleep 400)
    (scan-timer-pulse state)
    (print-state state 1100 "Completed")
    
    (println "\n  --> Pulse lasted exactly 1 second!"))
  
  ;; Test 4: Timer CYCLE (repeating waveform)
  (println "\n\n--- TEST 4: Timer CYCLE (repeating waveform) ---")
  (println "Creates repeating pattern: 500ms LOW, 800ms HIGH")
  (let [state (setup-plc)]
    (reset! (:start-btn (:inputs state)) 1)
    
    (doseq [t [0 300 600 900 1200 1500 1800 2100 2400]]
      (Thread/sleep (if (zero? t) 0 300))
      (scan-timer-cycle state)
      (print-state state t "Cycling"))
    
    (reset! (:start-btn (:inputs state)) 0)
    (scan-timer-cycle state)
    (println "\n  --> Cycle alternates: LOW (500ms) → HIGH (800ms)"))
  
  (println "\n\n=== Timer Examples Complete ===")
  (println "\nTimer Summary:")
  (println "- timer-on:    Delays OUTPUT turning on")
  (println "- timer-off:   Delays OUTPUT turning off")
  (println "- timer-pulse: Fixed-width one-shot pulse")
  (println "- timer-cycle: Repeating LOW/HIGH waveform"))

;; Run the example if this file is executed
(comment
  (-main))
