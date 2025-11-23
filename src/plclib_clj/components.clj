(ns plclib-clj.components
  "PLC Components: Counter, Shift Register, Stack, and Pulse detection.
   
   These components maintain internal state and provide PLC-style functionality."
  (:require [plclib-clj.core :as plc]))

;; ============================================================================
;; Counter Component
;; ============================================================================

(defrecord Counter [pv        ; preset value
                    ct        ; current count
                    uQ        ; upper Q output (1 when count reaches preset)
                    lQ        ; lower Q output (1 when count reaches 0)
                    ct-up-edge    ; rising edge detect for up counter
                    ct-down-edge]) ; rising edge detect for down counter

(defn make-counter
  "Create a new counter with preset value.
   
   Options:
   - :preset-value - the target count value (required)
   - :direction - 0 for up counter (default), 1 for down counter"
  ([preset-value]
   (make-counter preset-value 0))
  ([preset-value direction]
   (if (zero? direction)
     ;; Up counter defaults
     (->Counter preset-value 0 0 1 0 0)
     ;; Down counter defaults
     (->Counter preset-value preset-value 1 0 0 0))))

(defn counter-preset-value
  "Return the preset value of the counter."
  [counter]
  (:pv counter))

(defn counter-count
  "Return the current count value."
  [counter]
  (:ct counter))

(defn counter-upper-q
  "Return upper Q output (1 when up count reaches preset).
   Also sets scan value to the Q value."
  [counter]
  (plc/set-scan-value! (:uQ counter))
  (:uQ counter))

(defn counter-lower-q
  "Return lower Q output (1 when down count reaches 0).
   Also sets scan value to the Q value."
  [counter]
  (plc/set-scan-value! (:lQ counter))
  (:lQ counter))

(defn counter-clear
  "Clear counter if scan value is 1.
   Returns updated counter."
  [counter]
  (if (= 1 @plc/*scan-value*)
    (->Counter (:pv counter) 0 0 1 0 0)
    counter))

(defn counter-preset
  "Preset counter to preset value if scan value is 1.
   Returns updated counter."
  [counter]
  (if (= 1 @plc/*scan-value*)
    (->Counter (:pv counter) (:pv counter) 1 0 0 0)
    counter))

(defn counter-count-up
  "Count up on rising edge of scan value.
   Returns updated counter."
  [counter]
  (if (not= (:ct counter) (:pv counter))
    ;; Not yet finished counting
    (if (zero? @plc/*scan-value*)
      ;; Clock = 0, clear edge detect
      (assoc counter :ct-up-edge 0)
      ;; Clock = 1
      (if (zero? (:ct-up-edge counter))
        ;; Rising edge detected - increment count
        (let [new-ct (inc (:ct counter))
              at-preset? (= new-ct (:pv counter))]
          (-> counter
              (assoc :ct-up-edge 1)
              (assoc :ct new-ct)
              (assoc :uQ (if at-preset? 1 0))
              (assoc :lQ (if at-preset? 0 0))))
        ;; No edge, return unchanged
        counter))
    ;; Finished counting
    counter))

(defn counter-count-down
  "Count down on rising edge of scan value.
   Returns updated counter."
  [counter]
  (if (not (zero? (:ct counter)))
    ;; Not yet finished counting
    (if (zero? @plc/*scan-value*)
      ;; Clock = 0, clear edge detect
      (assoc counter :ct-down-edge 0)
      ;; Clock = 1
      (if (zero? (:ct-down-edge counter))
        ;; Rising edge detected - decrement count
        (let [new-ct (dec (:ct counter))
              at-zero? (zero? new-ct)]
          (-> counter
              (assoc :ct-down-edge 1)
              (assoc :ct new-ct)
              (assoc :uQ (if at-zero? 0 0))
              (assoc :lQ (if at-zero? 1 0))))
        ;; No edge, return unchanged
        counter))
    ;; Finished counting
    counter))

;; ============================================================================
;; Shift Register Component
;; ============================================================================

(defrecord ShiftRegister [sreg         ; shift register value (32-bit)
                          sr-left-edge  ; rising edge detect for left shift
                          sr-right-edge ; rising edge detect for right shift
                          inbit])       ; input bit to shift in

(defn make-shift-register
  "Create a new shift register.
   Optional initial value can be provided (default 0)."
  ([]
   (make-shift-register 0))
  ([initial-value]
   (->ShiftRegister initial-value 0 0 0)))

(defn shift-bit-value
  "Read a bit at specified position in shift register.
   Sets scan value to the bit value and returns it."
  [shift-reg bitno]
  (let [bit-val (if (bit-test (:sreg shift-reg) bitno) 1 0)]
    (plc/set-scan-value! bit-val)
    bit-val))

(defn shift-value
  "Return the current shift register value."
  [shift-reg]
  (:sreg shift-reg))

(defn shift-reset
  "Reset shift register if scan value is 1.
   Returns updated shift register."
  [shift-reg]
  (if (= 1 @plc/*scan-value*)
    (->ShiftRegister 0 0 0 0)
    shift-reg))

(defn shift-input-bit
  "Set the input bit based on scan value.
   Returns updated shift register."
  [shift-reg]
  (assoc shift-reg :inbit (if (zero? @plc/*scan-value*) 0 1)))

(defn shift-right
  "Shift right on rising edge of scan value.
   Shifts in the input bit on the left.
   Returns updated shift register."
  [shift-reg]
  (if (zero? @plc/*scan-value*)
    ;; Clock = 0, clear edge detect
    (assoc shift-reg :sr-right-edge 0)
    ;; Clock = 1
    (if (zero? (:sr-right-edge shift-reg))
      ;; Rising edge detected - shift right
      (let [new-sreg (unsigned-bit-shift-right (:sreg shift-reg) 1)
            new-sreg (if (= 1 (:inbit shift-reg))
                      (bit-set new-sreg 15)
                      new-sreg)]
        (-> shift-reg
            (assoc :sr-right-edge 1)
            (assoc :sreg new-sreg)))
      ;; No edge
      shift-reg)))

(defn shift-left
  "Shift left on rising edge of scan value.
   Shifts in the input bit on the right.
   Returns updated shift register."
  [shift-reg]
  (if (zero? @plc/*scan-value*)
    ;; Clock = 0, clear edge detect
    (assoc shift-reg :sr-left-edge 0)
    ;; Clock = 1
    (if (zero? (:sr-left-edge shift-reg))
      ;; Rising edge detected - shift left
      (let [new-sreg (bit-shift-left (:sreg shift-reg) 1)
            new-sreg (if (= 1 (:inbit shift-reg))
                      (bit-set new-sreg 0)
                      new-sreg)]
        (-> shift-reg
            (assoc :sr-left-edge 1)
            (assoc :sreg new-sreg)))
      ;; No edge
      shift-reg)))

;; ============================================================================
;; Stack Component
;; ============================================================================

(defrecord Stack [sreg]) ; 32-bit stack register

(defn make-stack
  "Create a new stack (32-bit)."
  []
  (->Stack 0))

(defn stack-push
  "Push scan value onto the stack.
   Shifts stack right and adds scan value at leftmost position.
   Returns updated stack."
  [stack]
  (let [new-sreg (unsigned-bit-shift-right (:sreg stack) 1)
        new-sreg (if (= 1 @plc/*scan-value*)
                  (bit-set new-sreg 31)
                  (bit-clear new-sreg 31))]
    (->Stack new-sreg)))

(defn stack-pop
  "Pop value from stack into scan value.
   Sets scan value to leftmost bit and shifts stack left.
   Returns updated stack."
  [stack]
  (let [top-bit (if (bit-test (:sreg stack) 31) 1 0)
        new-sreg (bit-shift-left (:sreg stack) 1)]
    (plc/set-scan-value! top-bit)
    (->Stack new-sreg)))

(defn stack-or-block
  "OR scan value with value popped from stack.
   Returns updated stack."
  [stack]
  (let [top-bit (if (bit-test (:sreg stack) 31) 1 0)
        new-sreg (bit-shift-left (:sreg stack) 1)]
    (plc/set-scan-value! (bit-or @plc/*scan-value* top-bit))
    (->Stack new-sreg)))

(defn stack-and-block
  "AND scan value with value popped from stack.
   Returns updated stack."
  [stack]
  (let [top-bit (if (bit-test (:sreg stack) 31) 1 0)
        new-sreg (bit-shift-left (:sreg stack) 1)]
    (plc/set-scan-value! (bit-and @plc/*scan-value* top-bit))
    (->Stack new-sreg)))

;; ============================================================================
;; Pulse Detection Component
;; ============================================================================

(defrecord Pulse [pulse-input    ; tracks current input state
                  pulse-up-edge   ; rising edge detected flag
                  pulse-down-edge]) ; falling edge detected flag

(defn make-pulse
  "Create a new pulse detector."
  []
  (->Pulse 0 0 0))

(defn pulse-in-clock
  "Read the clock input and detect edges.
   Compares scan value with previous input to detect rising/falling edges.
   Returns updated pulse detector."
  [pulse]
  (let [sv @plc/*scan-value*]
    (if (not= sv (:pulse-input pulse))
      ;; Edge detected
      (if (= 1 sv)
        ;; Rising edge
        (->Pulse 1 1 0)
        ;; Falling edge
        (->Pulse 0 0 1))
      ;; No change - clear edge detects
      (->Pulse (:pulse-input pulse) 0 0))))

(defn pulse-rising
  "Check if rising edge was detected.
   Sets scan value to 1 if rising edge detected, 0 otherwise."
  [pulse]
  (plc/set-scan-value! (:pulse-up-edge pulse))
  (:pulse-up-edge pulse))

(defn pulse-falling
  "Check if falling edge was detected.
   Sets scan value to 1 if falling edge detected, 0 otherwise."
  [pulse]
  (plc/set-scan-value! (:pulse-down-edge pulse))
  (:pulse-down-edge pulse))
