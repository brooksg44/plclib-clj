(ns examples.logic-example
  "Basic Boolean logic operations example - port of AndOrXorNot.ino
   
   This example demonstrates AND, OR, XOR, and NOT operations.
   
   In the original Arduino version:
   - Input switches on X0 (pin A0) and X1 (pin A1)
   - LED outputs on Y0, Y1, Y2, Y3 (pins 3, 5, 6, 9)
   
   In this Clojure version:
   - We use atoms to simulate inputs and outputs
   - The scan loop runs once with sample inputs"
  (:require [plclib-clj.core :as plc]))

(defn setup-plc
  "Initialize I/O (simulated with atoms)"
  []
  {:inputs {:X0 (atom 0) :X1 (atom 0)}
   :outputs {:Y0 (atom 0) :Y1 (atom 0) :Y2 (atom 0) :Y3 (atom 0)}})

(defn scan-cycle
  "Execute one PLC scan cycle with the given I/O map"
  [io]
  (let [{:keys [inputs outputs]} io]
    ;; AND operation: X0 AND X1 -> Y0
    (plc/in @(:X0 inputs))
    (plc/and-bit @(:X1 inputs))
    (plc/out (:Y0 outputs))
    
    ;; OR operation: X0 OR X1 -> Y1
    (plc/in @(:X0 inputs))
    (plc/or-bit @(:X1 inputs))
    (plc/out (:Y1 outputs))
    
    ;; XOR operation: X0 XOR X1 -> Y2
    (plc/in @(:X0 inputs))
    (plc/xor-bit @(:X1 inputs))
    (plc/out (:Y2 outputs))
    
    ;; NOT operation: NOT X0 -> Y3
    (plc/in @(:X0 inputs))
    (plc/out-not (:Y3 outputs))
    
    io))

(defn print-results
  "Print the current state of inputs and outputs"
  [io description]
  (println (str "\n" description))
  (println "Inputs: " 
           "X0=" @(:X0 (:inputs io)) 
           " X1=" @(:X1 (:inputs io)))
  (println "Outputs:" 
           "Y0(AND)=" @(:Y0 (:outputs io))
           " Y1(OR)=" @(:Y1 (:outputs io))
           " Y2(XOR)=" @(:Y2 (:outputs io))
           " Y3(NOT)=" @(:Y3 (:outputs io))))

(defn -main
  "Run the logic example with different input combinations"
  []
  (println "=== PLC Logic Example ===")
  
  (let [io (setup-plc)]
    ;; Test case 1: Both inputs LOW
    (reset! (:X0 (:inputs io)) 0)
    (reset! (:X1 (:inputs io)) 0)
    (scan-cycle io)
    (print-results io "Test 1: Both inputs LOW (0, 0)")
    
    ;; Test case 2: X0 HIGH, X1 LOW
    (reset! (:X0 (:inputs io)) 1)
    (reset! (:X1 (:inputs io)) 0)
    (scan-cycle io)
    (print-results io "Test 2: X0 HIGH, X1 LOW (1, 0)")
    
    ;; Test case 3: X0 LOW, X1 HIGH
    (reset! (:X0 (:inputs io)) 0)
    (reset! (:X1 (:inputs io)) 1)
    (scan-cycle io)
    (print-results io "Test 3: X0 LOW, X1 HIGH (0, 1)")
    
    ;; Test case 4: Both inputs HIGH
    (reset! (:X0 (:inputs io)) 1)
    (reset! (:X1 (:inputs io)) 1)
    (scan-cycle io)
    (print-results io "Test 4: Both inputs HIGH (1, 1)")))

;; Run the example if this file is executed
(comment
  (-main))
