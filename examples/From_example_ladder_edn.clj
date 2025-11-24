(ns From_example_ladder_edn
  "Generated from ladder logic editor"
  (:require [plclib-clj.core :as plc]
            [plclib-clj.timers :as tmr]
            [plclib-clj.components :as cmp]))

;; I/O Definitions
(def inputs {             :counter-trigger (atom 0)
             :motor (atom 0)
             :sensor-1 (atom 0)
             :sensor-2 (atom 0)
             :start-button (atom 0)
             :stop-button (atom 0)})

(def outputs {             :batch-done (atom 0)
             :motor (atom 0)
             :output-1 (atom 0)})

;; Timer state atoms
(def timer-timer-1 (atom 0))

;; Scan Cycle
(defn scan-cycle []
  "Main PLC scan cycle"
  ;; Rung 0
  (plc/in @(:start-button inputs))
  (plc/out (:motor outputs))

  ;; Rung 1
  (plc/in-not @(:stop-button inputs))
  (plc/in @(:motor inputs))
  (plc/out (:motor outputs))

  ;; Rung 3
  (plc/in @(:sensor-1 inputs))
  (plc/in @(:sensor-2 inputs))
  (tmr/timer-on timer-timer-1 2000)
  (plc/out (:output-1 outputs))

  ;; Rung 5
  (plc/in @(:counter-trigger inputs))
  ;; Counter counter-1 preset=10
  (plc/out (:batch-done outputs)))


;; Main Loop
(defn run-plc []
  "Run the PLC in a continuous loop"
  (println "Starting PLC...")
  (while true
    (scan-cycle)
    (Thread/sleep 10))) ; 10ms scan time

;; Uncomment to run:
;; (run-plc)
