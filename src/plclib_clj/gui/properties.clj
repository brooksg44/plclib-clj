(ns plclib-clj.gui.properties
  "Properties panel for editing element properties"
  (:require [cljfx.api :as fx]
            [plclib-clj.gui.state :as state]
            [plclib-clj.gui.elements :as elements]))

(defn update-element-var!
  "Update the variable name of the selected element"
  [element-id new-var]
  (state/update-element! element-id {:var new-var}))

(defn update-element-param!
  "Update a parameter of the selected element"
  [element-id param-key param-value]
  (let [element (state/get-element element-id)
        updated-params (assoc (:params element) param-key param-value)]
    (state/update-element! element-id {:params updated-params})))

(defn properties-field
  "Create a property field (label + text field)"
  [label value on-change]
  {:fx/type :h-box
   :spacing 10
   :padding 5
   :children
   [{:fx/type :label
     :text label
     :min-width 80}
    {:fx/type :text-field
     :text (str (or value ""))
     :on-text-changed on-change
     :h-box/hgrow :always}]})

(defn timer-properties
  "Properties for timer elements"
  [element]
  (let [element-id (:id element)
        delay (get-in element [:params :delay] 1000)]
    [{:fx/type :label
      :text "Timer Properties"
      :style "-fx-font-weight: bold; -fx-padding: 5;"}
     (properties-field 
       "Variable:" 
       (:var element)
       (fn [new-val] (update-element-var! element-id new-val)))
     (properties-field 
       "Delay (ms):" 
       delay
       (fn [new-val] 
         (when-let [parsed (try (Long/parseLong new-val) (catch Exception _ nil))]
           (update-element-param! element-id :delay parsed))))]))

(defn counter-properties
  "Properties for counter elements"
  [element]
  (let [element-id (:id element)
        preset (get-in element [:params :preset] 10)]
    [{:fx/type :label
      :text "Counter Properties"
      :style "-fx-font-weight: bold; -fx-padding: 5;"}
     (properties-field 
       "Variable:" 
       (:var element)
       (fn [new-val] (update-element-var! element-id new-val)))
     (properties-field 
       "Preset:" 
       preset
       (fn [new-val] 
         (when-let [parsed (try (Long/parseLong new-val) (catch Exception _ nil))]
           (update-element-param! element-id :preset parsed))))]))

(defn comparison-properties
  "Properties for comparison elements"
  [element]
  (let [element-id (:id element)
        compare-value (get-in element [:params :compare-value] 0)]
    [{:fx/type :label
      :text "Comparison Properties"
      :style "-fx-font-weight: bold; -fx-padding: 5;"}
     (properties-field 
       "Variable:" 
       (:var element)
       (fn [new-val] (update-element-var! element-id new-val)))
     (properties-field 
       "Compare Value:" 
       compare-value
       (fn [new-val] 
         (when-let [parsed (try (Long/parseLong new-val) (catch Exception _ nil))]
           (update-element-param! element-id :compare-value parsed))))]))

(defn basic-properties
  "Basic properties for simple elements (contacts, coils, etc.)"
  [element]
  (let [element-id (:id element)
        info (elements/element-info (:type element))]
    [{:fx/type :label
      :text (:name info)
      :style "-fx-font-weight: bold; -fx-padding: 5;"}
     {:fx/type :label
      :text (:description info)
      :style "-fx-padding: 5; -fx-text-fill: gray;"}
     (properties-field 
       "Variable:" 
       (:var element)
       (fn [new-val] (update-element-var! element-id new-val)))]))

(defn element-properties
  "Get properties fields for an element based on its type"
  [element]
  (case (:type element)
    (:timer-on :timer-off :timer-pulse :timer-cycle)
    (timer-properties element)
    
    :counter
    (counter-properties element)
    
    (:compare-gt :compare-lt)
    (comparison-properties element)
    
    ;; Default: basic properties
    (basic-properties element)))

(defn properties-panel-content
  "Content for properties panel when element is selected"
  [element]
  (vec (concat
         (element-properties element)
         [{:fx/type :separator}
          {:fx/type :button
           :text "Delete Element"
           :on-action (fn [_] 
                       (state/remove-element! (:id element))
                       (state/deselect-element!))
           :style "-fx-background-color: #f44336; -fx-text-fill: white;"}])))

(defn properties-panel-empty
  "Empty properties panel when nothing is selected"
  []
  [{:fx/type :label
    :text "No element selected"
    :style "-fx-text-fill: gray;"}
   {:fx/type :label
    :text "Click on an element to edit its properties"
    :style "-fx-text-fill: gray; -fx-font-size: 10;"}])

(defn properties-view
  "Properties panel view component"
  [{:keys [state]}]
  (let [selected-id (:selected-element state)
        selected-element (when selected-id (state/get-element selected-id))]
    {:fx/type :v-box
     :min-width 250
     :max-width 250
     :style "-fx-border-color: lightgray; -fx-border-width: 0 0 0 1;"
     :children
     (vec (concat
       [{:fx/type :label
         :text "Properties"
         :style "-fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 10;"}
        {:fx/type :separator}]
       (if selected-element
         (properties-panel-content selected-element)
         (properties-panel-empty))))}))
