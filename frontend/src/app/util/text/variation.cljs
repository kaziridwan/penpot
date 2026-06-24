;; This Source Code Form is subject to the terms of the Mozilla Public
;; License, v. 2.0. If a copy of the MPL was not distributed with this
;; file, You can obtain one at http://mozilla.org/MPL/2.0/.
;;
;; Copyright (c) KALEIDOS INC Sucursal en España SL

(ns app.util.text.variation
  "Helpers to convert between the CSS `font-variation-settings` string (how
  applied variable-font axis values are stored on text nodes) and a plain
  `{axis-tag -> number}` map (how the axis-slider UI and the WASM renderer
  bridge work with individual axes).

  Storage form is the CSS string so it round-trips natively through the text
  editor; see `app.common.types.text/text-font-attrs`."
  (:require
   [cuerdas.core :as str]))

;; A single `font-variation-settings` entry: an optionally-quoted 1-4 char axis
;; tag followed by a number, e.g. `\"wght\" 650` or `wght 650`.
(def ^:private entry-re
  #"^[\"']?([A-Za-z0-9 ]{1,4})[\"']?\s+(-?[0-9]*\.?[0-9]+)$")

(defn from-css
  "Parse a CSS `font-variation-settings` string into an ordered map of
  axis tag -> number. Returns an empty map for nil/blank/unparseable input.

  e.g. \"wght\" 650, \"wdth\" 100  ->  {\"wght\" 650 \"wdth\" 100}

  Non-string input (nil, or the `:multiple`/`:mixed` markers used for mixed
  selections) yields an empty map."
  [settings]
  (if-not (string? settings)
    {}
    (->> (str/split settings ",")
         (keep (fn [entry]
                 (when-let [[_ tag value] (re-find entry-re (str/trim entry))]
                   [tag (js/parseFloat value)])))
         (into {}))))

(defn to-css
  "Format an `{axis-tag -> number}` map into a CSS `font-variation-settings`
  string. Returns nil for an empty/nil map (so it can be dissoc'd / treated as
  \"use axis defaults\")."
  [axes]
  (when (seq axes)
    (->> axes
         (map (fn [[tag value]] (str "\"" tag "\" " value)))
         (str/join ", "))))

(defn axis-value
  "Read the current value for `tag` from a CSS `font-variation-settings`
  string, falling back to `default-value` when the axis is not present."
  [settings tag default-value]
  (get (from-css settings) tag default-value))

(defn set-axis
  "Return a new CSS `font-variation-settings` string with `tag` set to
  `value`, preserving all other axes. Removing all axes yields nil."
  [settings tag value]
  (-> (from-css settings)
      (assoc tag value)
      (to-css)))
