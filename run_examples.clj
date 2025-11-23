#!/usr/bin/env clojure

(ns run-examples
  "Interactive menu to run plclib-clj examples"
  (:require [clojure.string :as str]))

(def examples
  [{:id 1
    :name "Logic Example"
    :description "Basic AND, OR, XOR, NOT operations"
    :file "examples/logic_example.clj"
    :namespace "examples.logic-example"}
   {:id 2
    :name "Counter Example"
    :description "Up counter with debouncing, clear, and preset"
    :file "examples/counter_example.clj"
    :namespace "examples.counter-example"}
   {:id 3
    :name "Timers Example"
    :description "All four timer types (on-delay, off-delay, pulse, cycle)"
    :file "examples/timers_example.clj"
    :namespace "examples.timers-example"}])

(defn clear-screen []
  (print (str (char 27) "[2J"))
  (print (str (char 27) "[H"))
  (flush))

(defn print-header []
  (println "╔════════════════════════════════════════════════════════════╗")
  (println "║         plcLib for Clojure - Example Runner               ║")
  (println "╚════════════════════════════════════════════════════════════╝")
  (println))

(defn print-menu []
  (println "Available Examples:")
  (println)
  (doseq [example examples]
    (println (format "  [%d] %s" (:id example) (:name example)))
    (println (format "      %s" (:description example)))
    (println))
  (println "  [0] Exit")
  (println)
  (print "Enter your choice (0-3): ")
  (flush))

(defn read-choice []
  (try
    (let [input (read-line)]
      (when input
        (Integer/parseInt (str/trim input))))
    (catch Exception _
      nil)))

(defn run-example [example]
  (println)
  (println (str "═══════════════════════════════════════════════════════════"))
  (println (format " Running: %s" (:name example)))
  (println (str "═══════════════════════════════════════════════════════════"))
  (println)
  
  (try
    ;; Load and run the example
    (load-file (:file example))
    (let [ns-sym (symbol (:namespace example))
          main-fn (ns-resolve ns-sym '-main)]
      (if main-fn
        (main-fn)
        (println "Error: Could not find -main function")))
    
    (catch Exception e
      (println "Error running example:")
      (println (.getMessage e))))
  
  (println)
  (println "═══════════════════════════════════════════════════════════")
  (println)
  (print "Press Enter to return to menu...")
  (flush)
  (read-line))

(defn run-menu []
  (loop []
    (clear-screen)
    (print-header)
    (print-menu)
    
    (let [choice (read-choice)]
      (cond
        (nil? choice)
        (do
          (println "Invalid input. Please enter a number.")
          (Thread/sleep 1000)
          (recur))
        
        (zero? choice)
        (do
          (println)
          (println "Goodbye!")
          (System/exit 0))
        
        (and (>= choice 1) (<= choice (count examples)))
        (let [example (first (filter #(= (:id %) choice) examples))]
          (run-example example)
          (recur))
        
        :else
        (do
          (println (format "Invalid choice: %d. Please enter 0-%d." choice (count examples)))
          (Thread/sleep 1000)
          (recur))))))

(defn -main [& args]
  (if (seq args)
    ;; Command-line mode: run specific example by number
    (let [choice (try
                   (Integer/parseInt (first args))
                   (catch Exception _
                     (println "Usage: clojure -M run_examples.clj [1-3]")
                     (println "  1 - Logic Example")
                     (println "  2 - Counter Example")
                     (println "  3 - Timers Example")
                     (System/exit 1)))]
      (if-let [example (first (filter #(= (:id %) choice) examples))]
        (do
          (println (format "Running %s..." (:name example)))
          (println)
          (try
            (load-file (:file example))
            (let [ns-sym (symbol (:namespace example))
                  main-fn (ns-resolve ns-sym '-main)]
              (if main-fn
                (main-fn)
                (println "Error: Could not find -main function")))
            (catch Exception e
              (println "Error running example:")
              (println (.getMessage e)))))
        (do
          (println (format "Invalid example number: %d" choice))
          (System/exit 1))))
    ;; Interactive mode
    (run-menu)))

;; Auto-run when script is executed
(apply -main *command-line-args*)
