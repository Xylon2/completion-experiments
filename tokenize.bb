#!/usr/bin/env bb

(require '[babashka.http-client :as http]
         '[cheshire.core :as json]
         '[clojure.edn :as edn]
         '[clojure.java.io :as io])

(def config-path
  (-> (io/file *file*)
      (.getParentFile)
      (io/file "resources/config.edn")))

(defn load-config []
  (edn/read-string (slurp config-path)))

(let [text (first *command-line-args*)]
  (when (nil? text)
    (println "Usage: tokenize.bb <text>")
    (System/exit 1))

  (let [config   (load-config)
        base-url (-> config :llama-server-url (clojure.string/replace #"/$" ""))
        resp     (http/post (str base-url "/tokenize")
                            {:headers {"Content-Type" "application/json"}
                             :body (json/generate-string {:content text})})
        data     (json/parse-string (:body resp) true)]
    (println (str "tokens: " (:tokens data)))))
