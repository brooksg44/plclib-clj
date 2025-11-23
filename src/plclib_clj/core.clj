(ns plclib-clj.core
  "A Clojure port of plcLib - A Programmable Logic Controller (PLC) library.
   
   This library provides PLC-style programming constructs for control systems.
   Since Clojure doesn't directly interface with Arduino hardware, this implementation
   provides a functional API that can be used with any I/O abstraction layer.
   
   The library uses an atom to maintain the current scan value, mimicking the
   global scanValue variable from the original C++ implementation."
  (:gen-class))

;; ============================================================================
;; State Management
;; ============================================================================

(def ^:dynamic *scan-value*
  "Dynamic var holding the current scan value (0 or 1).
   This mimics the global scanValue variable from the C++ implementation."
  (atom 0))

(defn get-scan-value
  "Get the current scan value."
  []
  @*scan-value*)

(defn set-scan-value!
  "Set the scan value to v (coerced to 0 or 1)."
  [v]
  (reset! *scan-value* (if (zero? v) 0 1)))

(defn- update-scan-value!
  "Update scan value and return it."
  [v]
  (set-scan-value! v)
  v)

;; ============================================================================
;; Input Functions
;; ============================================================================

(defn in
  "Read an input value.
   - For functions: calls (input-fn) and sets scan value
   - For values: sets scan value to the input value
   Returns the scan value (0 or 1)."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! val)))

(defn in-not
  "Read an inverted input value.
   Returns 1 if input is 0, and 0 if input is 1."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! (if (zero? val) 1 0))))

(defn in-analog
  "Read an analog input value (0-1023 range typically).
   Sets scan value to the analog value."
  [input]
  (let [val (if (fn? input) (input) input)]
    (reset! *scan-value* val)
    val))

;; ============================================================================
;; Output Functions
;; ============================================================================

(defn out
  "Write scan value to an output.
   - For atoms/refs: updates the atom/ref with scan value
   - For functions: calls (output-fn scan-value)
   Returns the scan value."
  [output]
  (let [sv @*scan-value*
        val (if (zero? sv) 0 1)]
    (cond
      (instance? clojure.lang.Atom output) (reset! output val)
      (instance? clojure.lang.Ref output) (dosync (ref-set output val))
      (fn? output) (output val))
    val))

(defn out-not
  "Write inverted scan value to an output.
   Outputs 0 if scan value is 1, and 1 if scan value is 0."
  [output]
  (let [sv @*scan-value*
        val (if (zero? sv) 1 0)]
    (cond
      (instance? clojure.lang.Atom output) (reset! output val)
      (instance? clojure.lang.Ref output) (dosync (ref-set output val))
      (fn? output) (output val))
    @*scan-value*))

(defn out-pwm
  "Write PWM value to an output.
   The scan value (0-1023) is scaled to 0-255 for PWM output.
   - For atoms/refs: updates the atom/ref with scaled value
   - For functions: calls (output-fn scaled-value)
   Returns the original scan value."
  [output]
  (let [sv @*scan-value*
        scaled (quot sv 4)]  ; Divide by 4 to scale 0-1023 to 0-255
    (cond
      (instance? clojure.lang.Atom output) (reset! output scaled)
      (instance? clojure.lang.Ref output) (dosync (ref-set output scaled))
      (fn? output) (output scaled))
    sv))

;; ============================================================================
;; Logic Functions
;; ============================================================================

(defn and-bit
  "AND the current scan value with an input.
   Updates and returns the new scan value."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! (bit-and @*scan-value* val))))

(defn and-not-bit
  "AND the current scan value with the bitwise NOT of an input.
   Updates and returns the new scan value."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! (bit-and @*scan-value* (bit-not val)))))

(defn or-bit
  "OR the current scan value with an input.
   Updates and returns the new scan value."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! (bit-or @*scan-value* val))))

(defn or-not-bit
  "OR the current scan value with the inverted input.
   If scan value is already 1, returns 1.
   Otherwise returns 1 if input is 0, else 0."
  [input]
  (if (= 1 @*scan-value*)
    1
    (let [val (if (fn? input) (input) input)]
      (update-scan-value! (if (zero? val) 1 0)))))

(defn xor-bit
  "XOR the current scan value with an input.
   Updates and returns the new scan value."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! (bit-xor @*scan-value* val))))

;; ============================================================================
;; Comparison Functions
;; ============================================================================

(defn compare-gt
  "Test whether scan value is greater than input.
   Sets scan value to 1 if true, 0 otherwise."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! (if (> @*scan-value* val) 1 0))))

(defn compare-lt
  "Test whether scan value is less than input.
   Sets scan value to 1 if true, 0 otherwise."
  [input]
  (let [val (if (fn? input) (input) input)]
    (update-scan-value! (if (< @*scan-value* val) 1 0))))

;; ============================================================================
;; Latch, Set, and Reset Functions
;; ============================================================================

(defn latch
  "Set-Reset latch.
   Self-latches by ORing scan value with output, then ANDs with NOT of reset.
   - output: atom/ref to latch
   - reset: input value or function to read reset signal
   Returns the new scan value."
  [output reset]
  (let [reset-val (if (fn? reset) (reset) reset)
        output-val (if (instance? clojure.lang.Atom output) 
                     @output
                     (if (instance? clojure.lang.Ref output)
                       @output
                       0))
        new-val (bit-and (bit-or @*scan-value* output-val)
                        (bit-not reset-val))
        result (if (zero? new-val) 0 1)]
    (cond
      (instance? clojure.lang.Atom output) (reset! output result)
      (instance? clojure.lang.Ref output) (dosync (ref-set output result))
      (fn? output) (output result))
    (update-scan-value! result)))

(defn set-latch
  "Set a latched output.
   Self-latches by ORing scan value with output value.
   - output: atom/ref to set
   Returns the scan value."
  [output]
  (let [output-val (if (instance? clojure.lang.Atom output) 
                     @output
                     (if (instance? clojure.lang.Ref output)
                       @output
                       0))
        result (bit-or @*scan-value* output-val)]
    (when (= 1 result)
      (cond
        (instance? clojure.lang.Atom output) (reset! output 1)
        (instance? clojure.lang.Ref output) (dosync (ref-set output 1))
        (fn? output) (output 1)))
    (update-scan-value! result)))

(defn reset-latch
  "Reset (clear) a latched output.
   If scan value is 1, sets output to 0.
   - output: atom/ref to reset
   Returns the scan value."
  [output]
  (when (= 1 @*scan-value*)
    (cond
      (instance? clojure.lang.Atom output) (reset! output 0)
      (instance? clojure.lang.Ref output) (dosync (ref-set output 0))
      (fn? output) (output 0)))
  @*scan-value*)

;; ============================================================================
;; Helper Functions
;; ============================================================================

(defn current-millis
  "Get current time in milliseconds (Java compatibility)."
  []
  (System/currentTimeMillis))

(defn -main
  "Main entry point."
  [& args]
  (println "plcLib for Clojure - A PLC-style control library"))
