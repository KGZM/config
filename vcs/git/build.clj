(defn prepare [ctx]
  (spit (str (fs/build ctx "gitconfig"))
        (str "[user]\n"
             "    name = "  (or (System/getenv "GIT_USER_NAME")  "Your Name") "\n"
             "    email = " (or (System/getenv "GIT_USER_EMAIL") "you@example.com") "\n")))
