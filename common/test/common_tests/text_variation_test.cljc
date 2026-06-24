;; This Source Code Form is subject to the terms of the Mozilla Public
;; License, v. 2.0. If a copy of the MPL was not distributed with this
;; file, You can obtain one at http://mozilla.org/MPL/2.0/.
;;
;; Copyright (c) KALEIDOS INC Sucursal en España SL

(ns common-tests.text-variation-test
  "Schema coverage for the `:font-variation-settings` text attr (Phase 4/5b:
  stored as the CSS `font-variation-settings` string, not a map)."
  (:require
   [app.common.types.shape.text :as txt]
   [clojure.test :as t :include-macros true]))

(defn- content
  "A minimal valid text content; `extra` is merged into both the paragraph and
  the text node so a single map drives the schema check at both levels."
  [extra]
  {:type "root"
   :children
   [{:type "paragraph-set"
     :children
     [(merge
       {:type "paragraph"
        :children
        [(merge {:text "Variable"
                 :font-family "varfont"
                 :font-weight "400"
                 :font-style "normal"}
                extra)]}
       extra)]}]})

(t/deftest font-variation-settings-is-optional
  (t/testing "content without the attr is still valid (absent = use axis defaults)"
    (t/is (true? (boolean (txt/valid-content? (content {})))))))

(t/deftest font-variation-settings-accepts-css-string
  (t/testing "a CSS font-variation-settings string is accepted on paragraph + text node"
    (t/is (true? (boolean (txt/valid-content?
                           (content {:font-variation-settings "\"wght\" 700, \"opsz\" 18"})))))))

(t/deftest font-variation-settings-rejects-non-string
  (t/testing "a non-string value (e.g. the old map form, or a number) is rejected"
    (t/is (false? (boolean (txt/valid-content?
                            (content {:font-variation-settings {"wght" 700}})))))
    (t/is (false? (boolean (txt/valid-content?
                            (content {:font-variation-settings 700})))))))
