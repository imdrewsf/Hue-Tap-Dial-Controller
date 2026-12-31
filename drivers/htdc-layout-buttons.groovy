/*
 * HTDC Layout Buttons
 * Hue Tap Dial Controller v0.5.24 beta
 * https://github.com/imdrewsf/Hue-Tap-Dial-Controller
 * SPDX-License-Identifier: MIT
 *
 * MIT License
 *
 * Copyright (c) 2026 Andrew Peck
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

metadata {
    definition(name:'HTDC Layout Buttons', namespace:'imdrewsf', author:'Andrew Peck') {
        capability 'Sensor'; capability 'Actuator'
        capability 'PushableButton'; capability 'HoldableButton'; capability 'ReleasableButton'; capability 'DoubleTapableButton'
        attribute 'layoutStatus','enum',['active','inactive']
        attribute 'buttonGesture','string'; attribute 'lastButton','number'
        command 'loadLayout'
    }
}
void installed() {
    sendEvent(name:'numberOfButtons',value:4)
    // The Rotary Input assigns the initial status once it knows the active layout.
}
void setLayoutActive(Boolean active) {
    String status=active?'active':'inactive'
    if (device.currentValue('layoutStatus')?.toString()!=status) sendEvent(name:'layoutStatus',value:status)
}
void reportGesture(Integer n,String gesture,String source='physical') {
    if (!(n in (1..4))) return
    sendEvent(name:'lastButton',value:n,isStateChange:true)
    sendEvent(name:'buttonGesture',value:gesture,isStateChange:true)
    String attr=[push:'pushed',held:'held',released:'released',double:'doubleTapped'][gesture]
    if (attr) sendEvent(name:attr,value:n,isStateChange:true,type:source)
}
void loadLayout() { parent.loadLayoutFromChild(device.deviceNetworkId) }
void push(Number n) { parent.buttonFromLayoutChild(device.deviceNetworkId,n as Integer,'push') }
void hold(Number n) { parent.buttonFromLayoutChild(device.deviceNetworkId,n as Integer,'held') }
void release(Number n) { parent.buttonFromLayoutChild(device.deviceNetworkId,n as Integer,'released') }
void doubleTap(Number n) { parent.buttonFromLayoutChild(device.deviceNetworkId,n as Integer,'double') }
