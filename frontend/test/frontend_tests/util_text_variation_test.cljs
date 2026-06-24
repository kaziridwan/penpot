;; This Source Code Form is subject to the terms of the Mozilla Public
;; License, v. 2.0. If a copy of the MPL was not distributed with this
;; file, You can obtain one at http://mozilla.org/MPL/2.0/.
;;
;; Copyright (c) KALEIDOS INC Sucursal en España SL

(ns frontend-tests.util-text-variation-test
  (:require
   [app.util.text.variation :as variation]
   [cljs.test :as t :include-macros true]))

(t/deftest from-css-parsing
  (t/testing "parses quoted axis entries into a tag->number map"
    (t/is (= {"wght" 650 "wdth" 100}
             (variation/from-css "\"wght\" 650, \"wdth\" 100"))))

  (t/testing "parses unquoted and single-quoted tags"
    (t/is (= {"wght" 650} (variation/from-css "wght 650")))
    (t/is (= {"opsz" 18} (variation/from-css "'opsz' 18"))))

  (t/testing "parses negative and decimal values (e.g. slnt)"
    (t/is (= {"slnt" -10} (variation/from-css "\"slnt\" -10")))
    (t/is (= {"wght" 612.5} (variation/from-css "\"wght\" 612.5"))))

  (t/testing "tolerates extra whitespace around entries"
    (t/is (= {"wght" 650 "wdth" 100}
             (variation/from-css "  \"wght\" 650 ,  \"wdth\" 100 "))))

  (t/testing "non-string and unparseable inputs yield an empty map"
    (t/is (= {} (variation/from-css nil)))
    (t/is (= {} (variation/from-css "")))
    (t/is (= {} (variation/from-css :multiple)))
    (t/is (= {} (variation/from-css :mixed)))
    (t/is (= {} (variation/from-css "garbage without number")))))

(t/deftest to-css-formatting
  (t/testing "formats a map into a font-variation-settings string"
    (t/is (= "\"wght\" 650, \"wdth\" 100"
             (variation/to-css {"wght" 650 "wdth" 100}))))

  (t/testing "empty or nil maps yield nil (so the attr can be dissoc'd)"
    (t/is (nil? (variation/to-css {})))
    (t/is (nil? (variation/to-css nil)))))

(t/deftest css-roundtrip
  (t/testing "from-css and to-css round-trip a value"
    (let [s "\"wght\" 650, \"opsz\" 18"]
      (t/is (= s (-> s variation/from-css variation/to-css))))))

(t/deftest axis-value-lookup
  (t/testing "reads an axis value, falling back to the default when absent"
    (let [s "\"wght\" 650, \"opsz\" 18"]
      (t/is (= 650 (variation/axis-value s "wght" 400)))
      (t/is (= 18 (variation/axis-value s "opsz" 14)))
      (t/is (= 14 (variation/axis-value s "wdth" 14)))
      (t/is (= 100 (variation/axis-value nil "wght" 100))))))

(t/deftest set-axis-updates
  (t/testing "sets a new axis while preserving the others"
    (t/is (= "\"wght\" 650, \"opsz\" 24"
             (variation/set-axis "\"wght\" 650, \"opsz\" 18" "opsz" 24))))

  (t/testing "adds an axis to an empty/nil value"
    (t/is (= "\"wght\" 900" (variation/set-axis nil "wght" 900))))

  (t/testing "overwrites an existing axis value"
    (t/is (= "\"wght\" 900" (variation/set-axis "\"wght\" 400" "wght" 900)))))
