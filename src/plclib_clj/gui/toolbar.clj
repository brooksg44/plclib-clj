(ns plclib-clj.gui.toolbar
  "Toolbar component for element selection"
  (:require [cljfx.api :as fx]
            [plclib-clj.gui.state :as state]))

;; Toolbar button groups
(def contact-elements
  [{:type :no-contact :label "NO" :tooltip "Normally Open Contact"}
   {:type :nc-contact :label "NC" :tooltip "Normally Closed Contact"}])

(def coil-elements
  [{:type :coil :label "( )" :tooltip "Output Coil"}
   {:type :not-coil :label "(/)" :tooltip "NOT Coil"}
   {:type :set-coil :label "(S)" :tooltip "Set Coil"}
   {:type :reset-coil :label "(R)" :tooltip "Reset Coil"}])

(def timer-elements
  [{:type :timer-on :label "TON" :tooltip "On-Delay Timer"}
   {:type :timer-off :label "TOF" :tooltip "Off-Delay Timer"}
   {:type :timer-pulse :label "TP" :tooltip "Pulse Timer"}
   {:type :timer-cycle :label "TC" :tooltip "Cycle Timer"}])

(def special-elements
  [{:type :counter :label "CTR" :tooltip "Counter"}
   {:type :latch :label "SR" :tooltip "Set-Reset Latch"}
   {:type :compare-gt :label ">" :tooltip "Greater Than"}
   {:type :compare-lt :label "<" :tooltip "Less Than"}])

(def wire-elements
  [{:type :hline :label "─" :tooltip "Horizontal Line"}
   {:type :vline :label "│" :tooltip "Vertical Line"}])

(def tool-buttons
  [{:tool :select :label "Select" :tooltip "Select/Move Mode"}
   {:tool :delete :label "Delete" :tooltip "Delete Mode"}])

(defn toolbar-button
  "Create a toolbar button"
  [{:keys [label tooltip on-click active?]}]
  (cond-> {:fx/type :button
           :text label
           :on-action on-click
           :style (if active?
                    "-fx-background-color: #4CAF50; -fx-text-fill: white;"
                    "")
           :min-width 45
           :min-height 35}
    tooltip (assoc :tooltip {:fx/type :tooltip :text tooltip})))

(defn element-button
  "Create an element selection button"
  [{:keys [type label tooltip]} state]
  (toolbar-button
    {:label label
     :tooltip tooltip
     :active? (= type (:current-element-type state))
     :on-click (fn [_] (state/set-element-type! type))}))

(defn tool-button
  "Create a tool mode button"
  [{:keys [tool label tooltip]} state]
  (toolbar-button
    {:label label
     :tooltip tooltip
     :active? (and (= tool (:current-tool state))
                   (nil? (:current-element-type state)))
     :on-click (fn [_] 
                 (state/set-tool! tool)
                 (swap! state/*state assoc :current-element-type nil))}))

(defn toolbar-separator
  []
  {:fx/type :separator
   :orientation :vertical})

(defn toolbar-label
  [text]
  {:fx/type :label
   :text text
   :style "-fx-font-weight: bold; -fx-padding: 0 5 0 5;"})

(defn toolbar-view
  "Toolbar view component"
  [{:keys [state]}]
  {:fx/type :tool-bar
   :items (vec (concat
            [(toolbar-label "Tools")]
            (map #(tool-button % state) tool-buttons)
            [(toolbar-separator)]
            [(toolbar-label "Contacts")]
            (map #(element-button % state) contact-elements)
            [(toolbar-separator)]
            [(toolbar-label "Coils")]
            (map #(element-button % state) coil-elements)
            [(toolbar-separator)]
            [(toolbar-label "Timers")]
            (map #(element-button % state) timer-elements)
            [(toolbar-separator)]
            [(toolbar-label "Special")]
            (map #(element-button % state) special-elements)
            [(toolbar-separator)]
            [(toolbar-label "Wire")]
            (map #(element-button % state) wire-elements)))})
