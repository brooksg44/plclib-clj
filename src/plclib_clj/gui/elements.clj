(ns plclib-clj.gui.elements
  "Ladder logic element definitions and rendering functions"
  (:require [plclib-clj.gui.state :as state]))

;; Element data structure
;; {:id unique-id
;;  :type :no-contact | :nc-contact | :coil | etc.
;;  :col grid-column
;;  :row grid-row
;;  :var "variable-name"
;;  :params {:delay 1000 :preset 10 etc.}}

;; Element drawing functions
;; Each element is drawn relative to its grid position

(defn draw-contact
  "Draw a contact (NO or NC) on the graphics context"
  [gc x y size inverted? selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    
    ;; Draw contact symbol: two parallel lines
    (let [gap 6
          line-height (/ size 2)]
      ;; Left line
      (.strokeLine gc 
                   (+ x 5) (+ y (/ size 2) (- (/ line-height 2)))
                   (+ x 5) (+ y (/ size 2) (+ (/ line-height 2))))
      ;; Right line
      (.strokeLine gc 
                   (+ x size -5) (+ y (/ size 2) (- (/ line-height 2)))
                   (+ x size -5) (+ y (/ size 2) (+ (/ line-height 2))))
      
      ;; Horizontal lines connecting to contact
      (.strokeLine gc x (+ y (/ size 2)) (+ x 5) (+ y (/ size 2)))
      (.strokeLine gc (+ x size -5) (+ y (/ size 2)) (+ x size) (+ y (/ size 2)))
      
      ;; If NC (inverted), draw diagonal line through contact
      (when inverted?
        (.strokeLine gc 
                     (+ x 5) (+ y (/ size 2) (+ (/ line-height 2)))
                     (+ x size -5) (+ y (/ size 2) (- (/ line-height 2))))))))

(defn draw-coil
  "Draw an output coil on the graphics context"
  [gc x y size inverted? selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    
    ;; Draw coil symbol: circle
    (let [radius (/ size 4)
          cx (+ x (/ size 2))
          cy (+ y (/ size 2))]
      ;; Circle
      (.strokeOval gc 
                   (- cx radius) (- cy radius)
                   (* 2 radius) (* 2 radius))
      
      ;; Lines connecting to coil
      (.strokeLine gc x cy (- cx radius) cy)
      (.strokeLine gc (+ cx radius) cy (+ x size) cy)
      
      ;; If NOT coil, draw slash through it
      (when inverted?
        (.strokeLine gc 
                     (- cx radius) (- cy radius)
                     (+ cx radius) (+ cy radius))))))

(defn draw-set-coil
  "Draw a set coil (S)"
  [gc x y size selected?]
  (draw-coil gc x y size false selected?)
  (.setFill gc javafx.scene.paint.Color/BLACK)
  (.fillText gc "S" (+ x (/ size 2) -3) (+ y (/ size 2) 4)))

(defn draw-reset-coil
  "Draw a reset coil (R)"
  [gc x y size selected?]
  (draw-coil gc x y size false selected?)
  (.setFill gc javafx.scene.paint.Color/BLACK)
  (.fillText gc "R" (+ x (/ size 2) -3) (+ y (/ size 2) 4)))

(defn draw-timer
  "Draw a timer block"
  [gc x y size timer-type selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    (.setFill gc javafx.scene.paint.Color/WHITE)
    
    ;; Draw rectangle
    (.fillRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    (.strokeRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    
    ;; Draw timer label
    (.setFill gc javafx.scene.paint.Color/BLACK)
    (let [label (case timer-type
                  :timer-on "TON"
                  :timer-off "TOF"
                  :timer-pulse "TP"
                  :timer-cycle "TC"
                  "TMR")]
      (.fillText gc label (+ x (/ size 2) -8) (+ y (/ size 2) 4)))
    
    ;; Connection lines
    (.strokeLine gc x (+ y (/ size 2)) (+ x 5) (+ y (/ size 2)))
    (.strokeLine gc (+ x size -5) (+ y (/ size 2)) (+ x size) (+ y (/ size 2)))))

(defn draw-counter
  "Draw a counter block"
  [gc x y size selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    (.setFill gc javafx.scene.paint.Color/WHITE)
    
    ;; Draw rectangle
    (.fillRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    (.strokeRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    
    ;; Draw counter label
    (.setFill gc javafx.scene.paint.Color/BLACK)
    (.fillText gc "CTR" (+ x (/ size 2) -9) (+ y (/ size 2) 4))
    
    ;; Connection lines
    (.strokeLine gc x (+ y (/ size 2)) (+ x 5) (+ y (/ size 2)))
    (.strokeLine gc (+ x size -5) (+ y (/ size 2)) (+ x size) (+ y (/ size 2)))))

(defn draw-comparison
  "Draw a comparison block"
  [gc x y size comp-type selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    (.setFill gc javafx.scene.paint.Color/WHITE)
    
    ;; Draw rectangle
    (.fillRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    (.strokeRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    
    ;; Draw comparison operator
    (.setFill gc javafx.scene.paint.Color/BLACK)
    (let [label (case comp-type
                  :compare-gt ">"
                  :compare-lt "<"
                  "=")]
      (.fillText gc label (+ x (/ size 2) -3) (+ y (/ size 2) 4)))
    
    ;; Connection lines
    (.strokeLine gc x (+ y (/ size 2)) (+ x 5) (+ y (/ size 2)))
    (.strokeLine gc (+ x size -5) (+ y (/ size 2)) (+ x size) (+ y (/ size 2)))))

(defn draw-hline
  "Draw a horizontal line"
  [gc x y size selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    (.strokeLine gc x (+ y (/ size 2)) (+ x size) (+ y (/ size 2)))))

(defn draw-vline
  "Draw a vertical line"
  [gc x y size selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    (.strokeLine gc (+ x (/ size 2)) y (+ x (/ size 2)) (+ y size))))

(defn draw-latch
  "Draw a latch block"
  [gc x y size selected?]
  (let [color (if selected? javafx.scene.paint.Color/BLUE 
                            javafx.scene.paint.Color/BLACK)]
    (.setStroke gc color)
    (.setLineWidth gc 2.0)
    (.setFill gc javafx.scene.paint.Color/WHITE)
    
    ;; Draw rectangle
    (.fillRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    (.strokeRect gc (+ x 5) (+ y 5) (- size 10) (- size 10))
    
    ;; Draw latch label
    (.setFill gc javafx.scene.paint.Color/BLACK)
    (.fillText gc "SR" (+ x (/ size 2) -6) (+ y (/ size 2) 4))
    
    ;; Connection lines
    (.strokeLine gc x (+ y (/ size 2)) (+ x 5) (+ y (/ size 2)))
    (.strokeLine gc (+ x size -5) (+ y (/ size 2)) (+ x size) (+ y (/ size 2)))))

(defn draw-variable-label
  "Draw the variable name below an element"
  [gc x y size var-name]
  (when var-name
    (.setFill gc javafx.scene.paint.Color/BLACK)
    (.setFont gc (javafx.scene.text.Font. "System" 10))
    (.fillText gc var-name (+ x 2) (+ y size 10))))

;; Main element rendering dispatcher
(defn render-element
  "Render an element on the graphics context"
  [gc element selected?]
  (let [{:keys [type col row var params]} element
        grid-size state/grid-size
        x (* col grid-size)
        y (* row grid-size)]
    
    ;; Draw the element based on type
    (case type
      :no-contact (draw-contact gc x y grid-size false selected?)
      :nc-contact (draw-contact gc x y grid-size true selected?)
      :coil (draw-coil gc x y grid-size false selected?)
      :not-coil (draw-coil gc x y grid-size true selected?)
      :set-coil (draw-set-coil gc x y grid-size selected?)
      :reset-coil (draw-reset-coil gc x y grid-size selected?)
      :timer-on (draw-timer gc x y grid-size :timer-on selected?)
      :timer-off (draw-timer gc x y grid-size :timer-off selected?)
      :timer-pulse (draw-timer gc x y grid-size :timer-pulse selected?)
      :timer-cycle (draw-timer gc x y grid-size :timer-cycle selected?)
      :counter (draw-counter gc x y grid-size selected?)
      :compare-gt (draw-comparison gc x y grid-size :compare-gt selected?)
      :compare-lt (draw-comparison gc x y grid-size :compare-lt selected?)
      :latch (draw-latch gc x y grid-size selected?)
      :hline (draw-hline gc x y grid-size selected?)
      :vline (draw-vline gc x y grid-size selected?)
      nil) ; Unknown type
    
    ;; Draw variable label
    (when (not (#{:hline :vline} type))
      (draw-variable-label gc x y grid-size var))))

;; Element creation helpers
(defn make-element
  "Create a new element data structure"
  [type col row var & {:keys [params]}]
  {:type type
   :col col
   :row row
   :var var
   :params (or params {})})

;; Element type metadata
(defn element-info
  "Get display information for an element type"
  [element-type]
  (case element-type
    :no-contact {:name "NO Contact" :description "Normally Open contact"}
    :nc-contact {:name "NC Contact" :description "Normally Closed contact"}
    :coil {:name "Coil" :description "Output coil"}
    :not-coil {:name "NOT Coil" :description "Inverted output coil"}
    :set-coil {:name "Set Coil" :description "Set output (latching)"}
    :reset-coil {:name "Reset Coil" :description "Reset output (latching)"}
    :timer-on {:name "TON Timer" :description "On-delay timer"}
    :timer-off {:name "TOF Timer" :description "Off-delay timer"}
    :timer-pulse {:name "TP Timer" :description "Pulse timer"}
    :timer-cycle {:name "TC Timer" :description "Cycle timer"}
    :counter {:name "Counter" :description "Up/down counter"}
    :compare-gt {:name "Greater Than" :description "Compare >"}
    :compare-lt {:name "Less Than" :description "Compare <"}
    :latch {:name "Latch" :description "Set-Reset latch"}
    :hline {:name "H-Line" :description "Horizontal connection"}
    :vline {:name "V-Line" :description "Vertical connection"}
    {:name "Unknown" :description "Unknown element"}))
