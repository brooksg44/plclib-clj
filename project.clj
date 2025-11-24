(defproject plclib-clj "0.1.0-SNAPSHOT"
  :description "A Clojure port of plcLib - PLC-style control system programming library"
  :url "https://github.com/wditch/plcLib"
  :license {:name "GPL-3.0"
            :url "https://www.gnu.org/licenses/gpl-3.0.html"
            :comment "This is a port of plcLib, maintaining its GPL v3 license"}
  :dependencies [[org.clojure/clojure "1.12.2"]
                 [cljfx "1.10.5"]
                 [org.openjfx/javafx-controls "23"]
                 [org.openjfx/javafx-graphics "23"]
                 [org.openjfx/javafx-base "23"]
                 [org.openjfx/javafx-fxml "23"]]
  :main ^:skip-aot plclib-clj.core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}
             :gui {:main plclib-clj.gui.core}})
