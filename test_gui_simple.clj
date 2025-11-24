(ns test-gui
  (:require [cljfx.api :as fx])
  (:import [javafx.application Platform])
  (:gen-class))

(defn root-view [_]
  {:fx/type :stage
   :showing true
   :title "Test"
   :width 400
   :height 300
   :scene
   {:fx/type :scene
    :root
    {:fx/type :v-box
     :children
     [{:fx/type :label
       :text "Hello"}]}}})

(defn -main [& args]
  (Platform/setImplicitExit true)
  (let [renderer (fx/create-renderer
                   :middleware (fx/wrap-map-desc assoc :fx/type root-view))]
    (renderer {})
    (println "Test GUI started")))
