(ns plclib-clj.gui.state
  "Application state management for the ladder logic editor")

;; Grid constants
(def grid-size 40) ; Size of each grid cell in pixels
(def grid-cols 20) ; Number of columns (horizontal rungs, left to right)
(def grid-rows 20) ; Number of rows (vertical rungs, top to bottom)

;; Element types
(def element-types
  #{:no-contact      ; Normally Open contact
    :nc-contact      ; Normally Closed contact
    :coil            ; Output coil
    :not-coil        ; Inverted output coil
    :set-coil        ; Set coil
    :reset-coil      ; Reset coil
    :timer-on        ; On-delay timer
    :timer-off       ; Off-delay timer
    :timer-pulse     ; Pulse timer
    :timer-cycle     ; Cycle timer
    :latch           ; SR Latch
    :counter         ; Counter
    :compare-gt      ; Greater than comparison
    :compare-lt      ; Less than comparison
    :hline           ; Horizontal line
    :vline})         ; Vertical line

;; Tool modes
(def tool-modes
  #{:select         ; Selection/move mode
    :place          ; Place element mode
    :delete         ; Delete element mode
    :wire})         ; Wire/connect mode

;; Initial application state
(def initial-state
  {:ladder-diagram  []              ; Vector of ladder elements
   :selected-element nil            ; Currently selected element ID
   :current-tool     :select        ; Current tool mode
   :current-element-type nil        ; Element type to place
   :grid-visible?    true           ; Show/hide grid
   :file-path        nil            ; Current file path
   :modified?        false          ; Unsaved changes flag
   :zoom-level       1.0            ; Zoom level (1.0 = 100%)
   :canvas-offset    [0 0]          ; Canvas pan offset [x y]
   :next-id          0              ; Next element ID
   :properties-panel {:visible? true
                      :element-id nil} ; Properties panel state
   :status-message   "Ready"})      ; Status bar message

;; Application state atom
(defonce *state (atom initial-state))

;; State helper functions

(defn reset-state!
  "Reset state to initial values"
  []
  (reset! *state initial-state))

(defn set-tool!
  "Set the current tool mode"
  [tool]
  (when (tool-modes tool)
    (swap! *state assoc :current-tool tool)))

(defn set-element-type!
  "Set the current element type for placement"
  [element-type]
  (when (element-types element-type)
    (swap! *state assoc 
           :current-element-type element-type
           :current-tool :place)))

(defn add-element!
  "Add a new element to the ladder diagram"
  [element]
  (let [id (:next-id @*state)
        element-with-id (assoc element :id id)]
    (swap! *state 
           (fn [state]
             (-> state
                 (update :ladder-diagram conj element-with-id)
                 (update :next-id inc)
                 (assoc :modified? true))))
    id))

(defn remove-element!
  "Remove an element by ID"
  [element-id]
  (swap! *state
         (fn [state]
           (-> state
               (update :ladder-diagram 
                       (fn [diagram]
                         (vec (remove #(= (:id %) element-id) diagram))))
               (assoc :modified? true)))))

(defn update-element!
  "Update an element's properties"
  [element-id updates]
  (swap! *state
         (fn [state]
           (-> state
               (update :ladder-diagram
                       (fn [diagram]
                         (vec (map #(if (= (:id %) element-id)
                                     (merge % updates)
                                     %)
                                  diagram))))
               (assoc :modified? true)))))

(defn select-element!
  "Select an element by ID"
  [element-id]
  (swap! *state assoc :selected-element element-id))

(defn deselect-element!
  "Deselect the current element"
  []
  (swap! *state assoc :selected-element nil))

(defn get-element
  "Get an element by ID"
  [element-id]
  (first (filter #(= (:id %) element-id) 
                 (:ladder-diagram @*state))))

(defn get-selected-element
  "Get the currently selected element"
  []
  (when-let [id (:selected-element @*state)]
    (get-element id)))

(defn set-status!
  "Set the status bar message"
  [message]
  (swap! *state assoc :status-message message))

(defn set-file-path!
  "Set the current file path"
  [path]
  (swap! *state assoc :file-path path))

(defn mark-saved!
  "Mark the document as saved"
  []
  (swap! *state assoc :modified? false))

(defn toggle-grid!
  "Toggle grid visibility"
  []
  (swap! *state update :grid-visible? not))

(defn set-zoom!
  "Set the zoom level (0.5 to 2.0)"
  [zoom]
  (let [clamped-zoom (max 0.5 (min 2.0 zoom))]
    (swap! *state assoc :zoom-level clamped-zoom)))

(defn set-canvas-offset!
  "Set the canvas pan offset"
  [x y]
  (swap! *state assoc :canvas-offset [x y]))

;; Ladder diagram queries

(defn get-elements-at-position
  "Get all elements at a grid position [col row]"
  [[col row]]
  (filter #(and (= (:col %) col) (= (:row %) row))
          (:ladder-diagram @*state)))

(defn get-elements-in-range
  "Get all elements within a rectangular range"
  [col1 row1 col2 row2]
  (let [min-col (min col1 col2)
        max-col (max col1 col2)
        min-row (min row1 row2)
        max-row (max row1 row2)]
    (filter #(and (>= (:col %) min-col)
                  (<= (:col %) max-col)
                  (>= (:row %) min-row)
                  (<= (:row %) max-row))
            (:ladder-diagram @*state))))

(defn get-rung-elements
  "Get all elements on a specific rung (row)"
  [row]
  (filter #(= (:row %) row)
          (:ladder-diagram @*state)))

(defn position-occupied?
  "Check if a grid position is occupied"
  [[col row]]
  (seq (get-elements-at-position [col row])))
