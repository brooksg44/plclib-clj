(ns plclib-clj.gui.canvas
  "Drawing canvas component for ladder logic editor"
  (:require [cljfx.api :as fx]
            [plclib-clj.gui.state :as state]
            [plclib-clj.gui.elements :as elements])
  (:import [javafx.scene.canvas Canvas]
           [javafx.scene.paint Color]))

;; Canvas rendering functions

(defn draw-grid
  "Draw the background grid"
  [gc width height]
  (when (:grid-visible? @state/*state)
    (.setStroke gc Color/LIGHTGRAY)
    (.setLineWidth gc 0.5)
    
    ;; Draw vertical lines
    (doseq [col (range 0 (inc state/grid-cols))]
      (let [x (* col state/grid-size)]
        (.strokeLine gc x 0 x height)))
    
    ;; Draw horizontal lines
    (doseq [row (range 0 (inc state/grid-rows))]
      (let [y (* row state/grid-size)]
        (.strokeLine gc 0 y width y)))))

(defn draw-power-rails
  "Draw the left and right power rails"
  [gc width height]
  (.setStroke gc Color/BLACK)
  (.setLineWidth gc 3.0)
  
  ;; Left rail
  (.strokeLine gc 0 0 0 height)
  
  ;; Right rail
  (let [right-x (* state/grid-cols state/grid-size)]
    (.strokeLine gc right-x 0 right-x height)))

(defn render-canvas
  "Render the entire canvas"
  [{:keys [width height]}]
  (let [canvas (Canvas. width height)
        gc (.getGraphicsContext2D canvas)
        state @state/*state
        selected-id (:selected-element state)
        ladder-diagram (:ladder-diagram state)]
    
    ;; Clear canvas
    (.setFill gc Color/WHITE)
    (.fillRect gc 0 0 width height)
    
    ;; Draw grid
    (draw-grid gc width height)
    
    ;; Draw power rails
    (draw-power-rails gc width height)
    
    ;; Draw all elements
    (doseq [element ladder-diagram]
      (let [selected? (= (:id element) selected-id)]
        (elements/render-element gc element selected?)))
    
    canvas))

;; Mouse event handlers

(defn canvas-coords->grid-coords
  "Convert canvas pixel coordinates to grid coordinates"
  [x y]
  [(int (/ x state/grid-size))
   (int (/ y state/grid-size))])

(defn handle-canvas-click
  "Handle mouse click on canvas"
  [event]
  (let [target (.getTarget event)
        x (.getX event)
        y (.getY event)
        ;; Get position relative to the canvas if target is not the canvas
        canvas-x (if (instance? Canvas target)
                   x
                   (- x (.getLayoutX target)))
        canvas-y (if (instance? Canvas target)
                   y
                   (- y (.getLayoutY target)))
        [col row] (canvas-coords->grid-coords canvas-x canvas-y)
        current-tool (:current-tool @state/*state)
        current-type (:current-element-type @state/*state)]
    
    (case current-tool
      :select
      ;; Select element at position
      (let [elements-at-pos (state/get-elements-at-position [col row])]
        (if (seq elements-at-pos)
          (state/select-element! (:id (first elements-at-pos)))
          (state/deselect-element!)))
      
      :place
      ;; Place new element
      (when current-type
        (if (state/position-occupied? [col row])
          (state/set-status! "Position occupied!")
          (do
            (state/add-element! 
              (elements/make-element current-type col row nil))
            (state/set-status! (str "Placed " (name current-type) " at [" col "," row "]")))))
      
      :delete
      ;; Delete element at position
      (let [elements-at-pos (state/get-elements-at-position [col row])]
        (doseq [element elements-at-pos]
          (state/remove-element! (:id element))
          (state/set-status! "Element deleted")))
      
      :wire
      ;; Wire mode (not implemented yet)
      (state/set-status! "Wire mode not yet implemented")
      
      nil)))

(defn handle-canvas-move
  "Handle mouse move on canvas"
  [event]
  (let [target (.getTarget event)
        x (.getX event)
        y (.getY event)
        ;; Get position relative to the canvas if target is not the canvas
        canvas-x (if (instance? Canvas target)
                   x
                   (- x (.getLayoutX target)))
        canvas-y (if (instance? Canvas target)
                   y
                   (- y (.getLayoutY target)))
        [col row] (canvas-coords->grid-coords canvas-x canvas-y)]
    (state/set-status! (str "Position: [" col "," row "]"))))

;; Canvas component definition

(defn canvas-view
  "Canvas view component"
  [{app-state :state}]
  (let [width (* state/grid-size (inc state/grid-cols))
        height (* state/grid-size (inc state/grid-rows))]
    {:fx/type :scroll-pane
     :fit-to-width false
     :fit-to-height false
     :content
     {:fx/type :stack-pane
      :on-mouse-clicked handle-canvas-click
      :on-mouse-moved handle-canvas-move
      :children
      [{:fx/type fx/ext-instance-factory
        :create #(render-canvas {:width width :height height})}]}}))
