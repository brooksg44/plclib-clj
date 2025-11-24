(ns plclib-clj.gui.codegen
  "Code generation for ladder diagrams"
  (:require [clojure.string :as str]
            [plclib-clj.gui.state :as state]))

(defn- collect-variables
  "Collect all unique variable names from the diagram"
  [diagram]
  (into #{} (comp (map :var) (remove nil?)) diagram))

(defn- variable-type
  "Determine if a variable is input or output based on element type"
  [element]
  (case (:type element)
    (:no-contact :nc-contact) :input
    (:coil :not-coil :set-coil :reset-coil) :output
    :both)) ; Timers, counters, etc. can be both

(defn- collect-io-variables
  "Collect input and output variables"
  [diagram]
  (let [vars-with-types (group-by #(variable-type %) diagram)
        inputs (set (keep :var (:input vars-with-types)))
        outputs (set (keep :var (:output vars-with-types)))]
    {:inputs inputs
     :outputs outputs}))

(defn- generate-io-declarations
  "Generate I/O atom declarations"
  [{:keys [inputs outputs]}]
  (let [input-decls (map #(str "             :" % " (atom 0)") (sort inputs))
        output-decls (map #(str "             :" % " (atom 0)") (sort outputs))]
    (str "(def inputs {" 
         (str/join "\n" input-decls) "})\n\n"
         "(def outputs {"
         (str/join "\n" output-decls) "})\n")))

(defn- element->code
  "Generate code for a single element"
  [element]
  (let [var-ref (if (:var element)
                  (str "@(:" (:var element) " inputs)")
                  "0")
        out-ref (if (:var element)
                   (str "(:" (:var element) " outputs)")
                   "(atom 0)")]
    (case (:type element)
      :no-contact
      (str "(plc/in " var-ref ")")
      
      :nc-contact
      (str "(plc/in-not " var-ref ")")
      
      :coil
      (str "(plc/out " out-ref ")")
      
      :not-coil
      (str "(plc/out-not " out-ref ")")
      
      :set-coil
      (str "(plc/set-latch " out-ref ")")
      
      :reset-coil
      (str "(plc/reset-latch " out-ref ")")
      
      :timer-on
      (let [delay (get-in element [:params :delay] 1000)
            timer-var (str "timer-" (:var element))]
        (str "(tmr/timer-on " timer-var " " delay ")"))
      
      :timer-off
      (let [delay (get-in element [:params :delay] 1000)
            timer-var (str "timer-" (:var element))]
        (str "(tmr/timer-off " timer-var " " delay ")"))
      
      :timer-pulse
      (let [delay (get-in element [:params :delay] 1000)
            timer-var (str "timer-" (:var element))]
        (str "(tmr/timer-pulse " timer-var " " delay ")"))
      
      :latch
      (str "(plc/latch " out-ref " reset-input)")
      
      :counter
      (let [preset (get-in element [:params :preset] 10)]
        (str ";; Counter " (:var element) " preset=" preset))
      
      :compare-gt
      (let [value (get-in element [:params :compare-value] 0)]
        (str "(plc/compare-gt " value ")"))
      
      :compare-lt
      (let [value (get-in element [:params :compare-value] 0)]
        (str "(plc/compare-lt " value ")"))
      
      :hline
      nil ; Lines don't generate code
      
      :vline
      nil
      
      ;; Default
      (str ";; Unsupported element: " (:type element)))))

(defn- collect-timer-declarations
  "Collect timer state declarations"
  [diagram]
  (let [timer-elements (filter #(#{:timer-on :timer-off :timer-pulse :timer-cycle} 
                                  (:type %)) diagram)]
    (when (seq timer-elements)
      (str "\n;; Timer state atoms\n"
           (str/join "\n"
                     (map #(str "(def timer-" (:var %) " (atom 0))")
                          (filter :var timer-elements)))
           "\n"))))

(defn- generate-rung-code
  "Generate code for a single rung (row)"
  [row diagram]
  (let [elements (sort-by :col (filter #(= (:row %) row) diagram))
        code-lines (keep element->code elements)]
    (when (seq code-lines)
      (str "  ;; Rung " row "\n  "
           (str/join "\n  " code-lines)))))

(defn- generate-scan-cycle
  "Generate the scan-cycle function"
  [diagram]
  (let [rows (sort (distinct (map :row diagram)))
        rung-codes (keep #(generate-rung-code % diagram) rows)]
    (str "(defn scan-cycle []\n"
         "  \"Main PLC scan cycle\"\n"
         (if (seq rung-codes)
           (str/join "\n\n" rung-codes)
           "  ;; Empty ladder diagram")
         ")\n")))

(defn generate-code
  "Generate complete Clojure code from ladder diagram"
  [diagram project-name]
  (let [io-vars (collect-io-variables diagram)
        timer-decls (collect-timer-declarations diagram)]
    (str "(ns " (or project-name "generated-ladder") "\n"
         "  \"Generated from ladder logic editor\"\n"
         "  (:require [plclib-clj.core :as plc]\n"
         "            [plclib-clj.timers :as tmr]\n"
         "            [plclib-clj.components :as cmp]))\n\n"
         ";; I/O Definitions\n"
         (generate-io-declarations io-vars)
         timer-decls
         "\n;; Scan Cycle\n"
         (generate-scan-cycle diagram)
         "\n\n;; Main Loop\n"
         "(defn run-plc []\n"
         "  \"Run the PLC in a continuous loop\"\n"
         "  (println \"Starting PLC...\")\n"
         "  (while true\n"
         "    (scan-cycle)\n"
         "    (Thread/sleep 10))) ; 10ms scan time\n\n"
         ";; Uncomment to run:\n"
         ";; (run-plc)\n")))

;; File I/O

(defn save-diagram
  "Save ladder diagram to EDN file"
  [diagram file-path]
  (try
    (spit file-path (pr-str diagram))
    (state/mark-saved!)
    (state/set-file-path! file-path)
    (state/set-status! (str "Saved to " file-path))
    true
    (catch Exception e
      (state/set-status! (str "Error saving: " (.getMessage e)))
      false)))

(defn load-diagram
  "Load ladder diagram from EDN file"
  [file-path]
  (try
    (let [diagram (read-string (slurp file-path))]
      (swap! state/*state assoc
             :ladder-diagram diagram
             :file-path file-path
             :modified? false
             :next-id (inc (apply max 0 (map :id diagram))))
      (state/set-status! (str "Loaded from " file-path))
      true)
    (catch Exception e
      (state/set-status! (str "Error loading: " (.getMessage e)))
      false)))

(defn export-code
  "Export generated code to a Clojure file"
  [diagram file-path project-name]
  (try
    (let [code (generate-code diagram project-name)]
      (spit file-path code)
      (state/set-status! (str "Exported code to " file-path))
      true)
    (catch Exception e
      (state/set-status! (str "Error exporting: " (.getMessage e)))
      false)))
