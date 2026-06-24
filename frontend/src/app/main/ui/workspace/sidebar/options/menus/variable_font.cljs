;; This Source Code Form is subject to the terms of the Mozilla Public
;; License, v. 2.0. If a copy of the MPL was not distributed with this
;; file, You can obtain one at http://mozilla.org/MPL/2.0/.
;;
;; Copyright (c) KALEIDOS INC Sucursal en España SL

(ns app.main.ui.workspace.sidebar.options.menus.variable-font
  "Figma-like variable-font controls: a three-dot button in the typography
  panel (only for variable fonts) that opens a small tabbed panel to set
  OpenType `fvar` axis values. Tabs: basics / details / variable.

  Axis values are written to the text node's `:font-variation-settings`
  (a CSS string) via `app.util.text.variation`."
  (:require-macros [app.main.style :as stl])
  (:require
   [app.main.fonts :as fonts]
   [app.main.ui.components.dropdown :refer [dropdown]]
   [app.main.ui.components.radio-buttons :refer [radio-button radio-buttons]]
   [app.main.ui.ds.buttons.icon-button :refer [icon-button*]]
   [app.main.ui.ds.foundations.assets.icon :as i]
   [app.util.dom :as dom]
   [app.util.i18n :refer [tr]]
   [app.util.text.variation :as variation]
   [rumext.v2 :as mf]))

(defn- discrete-axis?
  "An axis is treated as discrete/boolean (Details tab) when its range spans
  exactly [0,1]; otherwise it is continuous (Variable tab, slider)."
  [{:keys [min max]}]
  (and (= 0 min) (= 1 max)))

(defn- axis-step
  [{:keys [min max] :as axis}]
  (cond
    (discrete-axis? axis) 1
    (<= (- max min) 2) 0.01
    :else 1))

(mf/defc axis-control*
  {::mf/private true}
  [{:keys [axis value on-change]}]
  (let [{:keys [tag name min max default]} axis
        value      (if (some? value) value default)
        on-input   (mf/use-fn
                    (mf/deps tag on-change)
                    (fn [event]
                      (let [v (-> event dom/get-target dom/get-value (js/parseFloat))]
                        (when-not (js/isNaN v)
                          (on-change tag v)))))]
    [:div {:class (stl/css :axis-row)}
     [:span {:class (stl/css :axis-label)
             :title tag}
      (or (not-empty name) tag)]
     [:input {:class (stl/css :axis-slider)
              :type "range"
              :min min
              :max max
              :step (axis-step axis)
              :value value
              :on-change on-input}]
     [:span {:class (stl/css :axis-value)} value]]))

(mf/defc variable-axes-tab*
  {::mf/private true}
  [{:keys [axes settings on-axis-change]}]
  (if (seq axes)
    [:div {:class (stl/css :axes-list)}
     (for [{:keys [tag] :as axis} axes]
       [:> axis-control* {:key tag
                          :axis axis
                          :value (variation/axis-value settings tag (:default axis))
                          :on-change on-axis-change}])]
    [:div {:class (stl/css :axes-empty)}
     (tr "workspace.options.variable-font.no-axes")]))

(mf/defc basics-tab*
  {::mf/private true}
  [{:keys [values on-change]}]
  (let [text-transform (:text-transform values "none")
        text-decoration (:text-decoration values "none")
        text-align (:text-align values "left")
        emit (fn [attr] (fn [value] (on-change {attr value})))]
    [:div {:class (stl/css :basics-tab)}
     [:div {:class (stl/css :basics-row)}
      [:span {:class (stl/css :basics-label)} (tr "workspace.options.text-options.text-section")]
      [:& radio-buttons {:selected text-align
                         :on-change (emit :text-align)
                         :name "variable-text-align"}
       [:& radio-button {:icon i/text-align-left :type "checkbox" :value "left" :id "vf-align-left"
                         :title (tr "workspace.options.text-options.text-align-left")}]
       [:& radio-button {:icon i/text-align-center :type "checkbox" :value "center" :id "vf-align-center"
                         :title (tr "workspace.options.text-options.text-align-center")}]
       [:& radio-button {:icon i/text-align-right :type "checkbox" :value "right" :id "vf-align-right"
                         :title (tr "workspace.options.text-options.text-align-right")}]
       [:& radio-button {:icon i/text-justify :type "checkbox" :value "justify" :id "vf-align-justify"
                         :title (tr "workspace.options.text-options.text-align-justify")}]]]
     [:div {:class (stl/css :basics-row)}
      [:span {:class (stl/css :basics-label)} (tr "inspect.attributes.typography.text-decoration")]
      [:& radio-buttons {:selected text-decoration
                         :on-change (emit :text-decoration)
                         :name "variable-text-decoration"}
       [:& radio-button {:icon i/remove :type "checkbox" :value "none" :id "vf-dec-none"
                         :title (tr "workspace.options.text-options.none")}]
       [:& radio-button {:icon i/text-underlined :type "checkbox" :value "underline" :id "vf-dec-underline"
                         :title (tr "workspace.options.text-options.underline")}]
       [:& radio-button {:icon i/text-stroked :type "checkbox" :value "line-through" :id "vf-dec-strike"
                         :title (tr "workspace.options.text-options.strikethrough")}]]]
     [:div {:class (stl/css :basics-row)}
      [:span {:class (stl/css :basics-label)} (tr "inspect.attributes.typography.text-transform")]
      [:& radio-buttons {:selected text-transform
                         :on-change (emit :text-transform)
                         :name "variable-text-transform"}
       [:& radio-button {:icon i/remove :type "checkbox" :value "none" :id "vf-case-none"
                         :title (tr "workspace.options.text-options.none")}]
       [:& radio-button {:icon i/text-uppercase :type "checkbox" :value "uppercase" :id "vf-case-upper"
                         :title (tr "inspect.attributes.typography.text-transform.uppercase")}]
       [:& radio-button {:icon i/text-lowercase :type "checkbox" :value "lowercase" :id "vf-case-lower"
                         :title (tr "inspect.attributes.typography.text-transform.lowercase")}]]]]))

(mf/defc variable-font-options*
  "Renders the three-dot button + tabbed axis panel for the currently selected
  font, but only when that font exposes OpenType variable-font axes."
  [{:keys [values on-change]}]
  ;; NOTE: all hooks must run unconditionally (rules of hooks), so they are
  ;; declared before the `when` that may skip rendering for non-variable fonts.
  (let [font-id          (:font-id values)
        font-variant-id  (:font-variant-id values)
        axes             (fonts/get-variation-axes font-id font-variant-id)
        settings         (:font-variation-settings values)

        open?      (mf/use-state false)
        active-tab (mf/use-state "variable")
        panel-ref  (mf/use-ref nil)

        on-axis-change
        (mf/use-fn
         (mf/deps settings on-change)
         (fn [tag v]
           (on-change {:font-variation-settings (variation/set-axis settings tag v)})))

        ;; Stop propagation so this click does not also reach the `dropdown`
        ;; document listener (which would treat it as an outside-click and fight
        ;; the toggle). Mirrors the pill-actions menu pattern in component.cljs.
        toggle (mf/use-fn
                (fn [event]
                  (dom/prevent-default event)
                  (dom/stop-propagation event)
                  (swap! open? not)))
        close  (mf/use-fn (fn [] (reset! open? false)))]
    (when (seq axes)
      (let [continuous (remove discrete-axis? axes)
            discrete   (filter discrete-axis? axes)
            set-tab    (fn [tab] #(reset! active-tab tab))]

        [:div {:class (stl/css :variable-font)
               :ref panel-ref}
         [:> icon-button* {:variant "ghost"
                           :aria-label (tr "workspace.options.variable-font.title")
                           :on-click toggle
                           :icon i/menu}]
         ;; `dropdown` closes the panel on outside-click / Esc; `container` scopes
         ;; "outside" to this whole component so the toggle button and the sliders
         ;; (both inside `panel-ref`) don't self-close it.
         [:& dropdown {:show @open?
                       :on-close close
                       :container panel-ref}
          [:div {:class (stl/css :variable-font-panel)}
           [:div {:class (stl/css :variable-font-header)}
            [:span {:class (stl/css :variable-font-title)}
             (tr "workspace.options.variable-font.title")]
            [:> icon-button* {:variant "ghost"
                              :aria-label (tr "labels.close")
                              :on-click close
                              :icon i/close}]]
           [:div {:class (stl/css :variable-font-tabs)}
            (for [[tab label] [["basics" (tr "workspace.options.variable-font.tab-basics")]
                               ["details" (tr "workspace.options.variable-font.tab-details")]
                               ["variable" (tr "workspace.options.variable-font.tab-variable")]]]
              [:button {:key tab
                        :class (stl/css-case :variable-font-tab true
                                             :selected (= @active-tab tab))
                        :on-click (set-tab tab)}
               label])]
           [:div {:class (stl/css :variable-font-content)}
            (case @active-tab
              "basics"  [:> basics-tab* {:values values :on-change on-change}]
              "details" [:> variable-axes-tab* {:axes discrete
                                                :settings settings
                                                :on-axis-change on-axis-change}]
              "variable" [:> variable-axes-tab* {:axes continuous
                                                 :settings settings
                                                 :on-axis-change on-axis-change}]
              nil)]]]]))))
