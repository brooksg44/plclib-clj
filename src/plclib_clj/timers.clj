(ns plclib-clj.timers
  "Timer functions for PLC-style control.
   
   All timer functions require a timer-state atom to track timing information.
   Timer periods are specified in milliseconds."
  (:require [plclib-clj.core :as plc]))

(defn timer-on
  "On-delay timer - requires continuously enabled input from previous scan value.
   
   If scan value is 0, timer is disabled and timer-state is reset to 0.
   If scan value is 1:
     - Timer starts counting if not already started
     - Returns 1 when timer-period milliseconds have elapsed
     - Returns 0 while counting
   
   Parameters:
   - timer-state: atom containing timer state (0 = not started, or timestamp)
   - timer-period: duration in milliseconds
   
   Returns: 1 if finished, 0 if not started/not finished"
  [timer-state timer-period]
  (let [sv @plc/*scan-value*]
    (if (zero? sv)
      ;; Timer is disabled
      (do
        (reset! timer-state 0)
        (plc/set-scan-value! 0))
      ;; Timer is enabled
      (if (zero? @timer-state)
        ;; Timer hasn't started yet
        (do
          (reset! timer-state (plc/current-millis))
          (plc/set-scan-value! 0))
        ;; Timer is active and counting
        (if (>= (- (plc/current-millis) @timer-state) timer-period)
          (plc/set-scan-value! 1)
          (plc/set-scan-value! 0))))
    @plc/*scan-value*))

(defn timer-pulse
  "Fixed width pulse timer - enabled by momentary input from previous scan value.
   
   Once triggered, produces a pulse of timer-period milliseconds duration.
   Will not re-trigger until the trigger input goes low after pulse completes.
   
   Parameters:
   - timer-state: atom containing timer state (0 = not started, or timestamp)
   - timer-period: pulse duration in milliseconds
   
   Returns: 1 while pulse is active, 0 otherwise"
  [timer-state timer-period]
  (let [sv @plc/*scan-value*]
    (if (or (= 1 sv) (not (zero? @timer-state)))
      ;; Timer is enabled
      (if (zero? @timer-state)
        ;; Timer hasn't started yet
        (do
          (reset! timer-state (plc/current-millis))
          (plc/set-scan-value! 1))
        ;; Timer is active and counting
        (if (>= (- (plc/current-millis) @timer-state) timer-period)
          ;; Timer has finished
          (if (zero? sv)
            ;; Finished AND trigger is low - re-enable timer
            (do
              (reset! timer-state 0)
              (plc/set-scan-value! 0))
            ;; Finished but trigger is still high - wait for it to go low
            (plc/set-scan-value! 0))
          ;; Timer has not finished - pulse still active
          (plc/set-scan-value! 1))))
    @plc/*scan-value*))

(defn timer-off
  "Off-delay timer - turns on immediately when enabled, then delays turning off.
   
   When scan value goes high, output goes high immediately.
   When scan value goes low, starts counting down timer-period before output goes low.
   
   Parameters:
   - timer-state: atom containing timer state (0 = not started, or timestamp)
   - timer-period: off-delay duration in milliseconds
   
   Returns: 1 while on or during off-delay, 0 after delay completes"
  [timer-state timer-period]
  (let [sv @plc/*scan-value*]
    (if (zero? sv)
      ;; Timer input is off
      (if (zero? @timer-state)
        ;; Timer is not started - do nothing, keep scan value at 0
        (plc/set-scan-value! 0)
        ;; Timer is active and counting
        (if (>= (- (plc/current-millis) @timer-state) timer-period)
          ;; Timer has finished
          (plc/set-scan-value! 0)
          ;; Timer has not finished - keep output high
          (plc/set-scan-value! 1)))
      ;; Timer input is high
      (do
        (reset! timer-state (plc/current-millis))
        (plc/set-scan-value! 1)))
    @plc/*scan-value*))

(defn timer-cycle
  "Cycle timer - creates a repeating pulse waveform when enabled.
   
   When enabled by scan value = 1, alternates between LOW and HIGH periods.
   Starts with LOW period (timer1-period), then HIGH period (timer2-period).
   
   Parameters:
   - timer1-state: atom for LOW period timer state
   - timer1-period: LOW period duration in milliseconds
   - timer2-state: atom for HIGH period timer state
   - timer2-period: HIGH period duration in milliseconds
   
   Returns: 0 during LOW period, 1 during HIGH period"
  [timer1-state timer1-period timer2-state timer2-period]
  (let [sv @plc/*scan-value*]
    (if (zero? sv)
      ;; Enable input is off - reset to start LOW pulse period when enabled
      (do
        (reset! timer2-state 0)
        (reset! timer1-state 1)
        (plc/set-scan-value! 0))
      ;; Enabled - run cycle
      (do
        ;; Check LOW pulse period
        (when (zero? @timer2-state)
          (if (= 1 @timer1-state)
            ;; LOW pulse period starting
            (reset! timer1-state (plc/current-millis))
            ;; Check if LOW pulse period has finished
            (when (>= (- (plc/current-millis) @timer1-state) timer1-period)
              (reset! timer1-state 0)
              (reset! timer2-state 1)))
          (plc/set-scan-value! 0))
        
        ;; Check HIGH pulse period
        (when (zero? @timer1-state)
          (if (= 1 @timer2-state)
            ;; HIGH pulse period starting
            (reset! timer2-state (plc/current-millis))
            ;; Check if HIGH pulse period has finished
            (when (>= (- (plc/current-millis) @timer2-state) timer2-period)
              (reset! timer2-state 0)
              (reset! timer1-state 1)))
          (plc/set-scan-value! 1))))
    @plc/*scan-value*))
