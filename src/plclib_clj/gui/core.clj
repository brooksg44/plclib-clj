(ns plclib-clj.gui.core
  "Main GUI application for ladder logic editor"
  (:require [cljfx.api :as fx]
            [plclib-clj.gui.state :as state]
            [plclib-clj.gui.canvas :as canvas]
            [plclib-clj.gui.toolbar :as toolbar]
            [plclib-clj.gui.properties :as properties]
            [plclib-clj.gui.codegen :as codegen])
  (:import [javafx.stage FileChooser FileChooser$ExtensionFilter Stage Window]
           [javafx.application Platform])
  (:gen-class))

;; File chooser helpers

(defn get-primary-stage
  "Get the primary stage window"
  []
  (first (filter #(instance? Stage %) (Window/getWindows))))

(defn show-save-dialog
  "Show save file dialog"
  []
  (let [chooser (FileChooser.)
        filter (FileChooser$ExtensionFilter. "Ladder Diagram Files" (into-array ["*.edn"]))
        stage (get-primary-stage)]
    (.setTitle chooser "Save Ladder Diagram")
    (.. chooser getExtensionFilters (add filter))
    (.showSaveDialog chooser stage)))

(defn show-open-dialog
  "Show open file dialog"
  []
  (let [chooser (FileChooser.)
        filter (FileChooser$ExtensionFilter. "Ladder Diagram Files" (into-array ["*.edn"]))
        stage (get-primary-stage)]
    (.setTitle chooser "Open Ladder Diagram")
    (.. chooser getExtensionFilters (add filter))
    (.showOpenDialog chooser stage)))

(defn show-export-dialog
  "Show export code dialog"
  []
  (let [chooser (FileChooser.)
        filter (FileChooser$ExtensionFilter. "Clojure Files" (into-array ["*.clj"]))
        stage (get-primary-stage)]
    (.setTitle chooser "Export Generated Code")
    (.. chooser getExtensionFilters (add filter))
    (.showSaveDialog chooser stage)))

;; Menu actions

(defn new-diagram! []
  (state/reset-state!)
  (state/set-status! "New diagram created"))

(defn save-diagram! []
  (if-let [path (:file-path @state/*state)]
    (codegen/save-diagram (:ladder-diagram @state/*state) path)
    (when-let [file (show-save-dialog)]
      (codegen/save-diagram (:ladder-diagram @state/*state) (.getPath file)))))

(defn save-as-diagram! []
  (when-let [file (show-save-dialog)]
    (codegen/save-diagram (:ladder-diagram @state/*state) (.getPath file))))

(defn open-diagram! []
  (when-let [file (show-open-dialog)]
    (codegen/load-diagram (.getPath file))))

(defn export-code! []
  (when-let [file (show-export-dialog)]
    (let [project-name (-> (.getName file)
                          (clojure.string/replace #"\.clj$" ""))]
      (codegen/export-code (:ladder-diagram @state/*state)
                          (.getPath file)
                          project-name))))

(defn exit-app! []
  (Platform/exit))

;; Menu bar

(defn menu-bar [{:keys [state]}]
  {:fx/type :menu-bar
   :menus
   [{:fx/type :menu
     :text "File"
     :items
     [{:fx/type :menu-item
       :text "New"
       :on-action (fn [_] (new-diagram!))}
      {:fx/type :menu-item
       :text "Open..."
       :on-action (fn [_] (open-diagram!))}
      {:fx/type :separator-menu-item}
      {:fx/type :menu-item
       :text "Save"
       :on-action (fn [_] (save-diagram!))}
      {:fx/type :menu-item
       :text "Save As..."
       :on-action (fn [_] (save-as-diagram!))}
      {:fx/type :separator-menu-item}
      {:fx/type :menu-item
       :text "Export Code..."
       :on-action (fn [_] (export-code!))}
      {:fx/type :separator-menu-item}
      {:fx/type :menu-item
       :text "Exit"
       :on-action (fn [_] (exit-app!))}]}
    
    {:fx/type :menu
     :text "Edit"
     :items
     [{:fx/type :menu-item
       :text "Clear Diagram"
       :on-action (fn [_] 
                   (swap! state/*state assoc :ladder-diagram [])
                   (state/set-status! "Diagram cleared"))}
      {:fx/type :separator-menu-item}
      {:fx/type :check-menu-item
       :text "Show Grid"
       :selected (true? (:grid-visible? state))
       :on-action (fn [_] (state/toggle-grid!))}]}
    
    {:fx/type :menu
     :text "View"
     :items
     [{:fx/type :menu-item
       :text "Zoom In"
       :on-action (fn [_] (state/set-zoom! (* (:zoom-level state) 1.2)))}
      {:fx/type :menu-item
       :text "Zoom Out"
       :on-action (fn [_] (state/set-zoom! (/ (:zoom-level state) 1.2)))}
      {:fx/type :menu-item
       :text "Reset Zoom"
       :on-action (fn [_] (state/set-zoom! 1.0))}]}
    
    {:fx/type :menu
     :text "Help"
     :items
     [{:fx/type :menu-item
       :text "About"
       :on-action (fn [_] 
                   (state/set-status! "plclib-clj Ladder Editor v0.1.0"))}]}]})

;; Status bar

(defn status-bar [{:keys [state]}]
  {:fx/type :h-box
   :style "-fx-background-color: #f0f0f0; -fx-border-color: lightgray; -fx-border-width: 1 0 0 0;"
   :padding 5
   :children
   [{:fx/type :label
     :text (:status-message state)
     :h-box/hgrow :always}
    {:fx/type :label
     :text (if (:modified? state) "Modified" "Saved")
     :style (if (:modified? state) 
              "-fx-text-fill: orange;"
              "-fx-text-fill: green;")}]})

;; Main window

(defn root-view [{:keys [state]}]
  {:fx/type :stage
   :showing true
   :title (str "plclib-clj Ladder Editor" 
               (when (:file-path state) 
                 (str " - " (:file-path state))))
   :width 1200
   :height 800
   :scene
   {:fx/type :scene
    :root
    {:fx/type :border-pane
     :top
     {:fx/type :v-box
      :children
      [(menu-bar {:state state})
       (toolbar/toolbar-view {:state state})]}
     :center
     (canvas/canvas-view {:state state})
     :right
     (properties/properties-view {:state state})
     :bottom
     (status-bar {:state state})}}})

;; Application state management for cljfx

(def *state-watcher
  (atom nil))

(defn start-state-watcher! [renderer]
  (when-let [old-watcher @*state-watcher]
    (remove-watch state/*state old-watcher))
  (let [watch-key (gensym "gui-watcher")]
    (reset! *state-watcher watch-key)
    (add-watch state/*state watch-key
               (fn [_ _ _ new-state]
                 (renderer {:state new-state})))))

;; Main entry point

(defn -main [& args]
  (Platform/setImplicitExit true)
  (let [renderer (fx/create-renderer
                   :middleware (fx/wrap-map-desc assoc :fx/type root-view)
                   :opts {:fx.opt/map-event-handler
                          (fn [event]
                            (prn "Event:" event))})]
    (start-state-watcher! renderer)
    (renderer {:state @state/*state})
    (println "Ladder Logic Editor started")
    (println "Click toolbar buttons to select elements, then click canvas to place them")))

;; For REPL development
(defonce *app (atom nil))

(defn start! []
  (Platform/setImplicitExit false)
  (when @*app
    (fx/unmount-renderer @state/*state @*app))
  (let [renderer (fx/create-renderer
                   :middleware (fx/wrap-map-desc assoc :fx/type root-view))]
    (start-state-watcher! renderer)
    (reset! *app renderer)
    (renderer {:state @state/*state})
    (println "App started")))

(defn stop! []
  (when @*app
    (fx/unmount-renderer @state/*state @*app)
    (reset! *app nil)
    (println "App stopped")))
