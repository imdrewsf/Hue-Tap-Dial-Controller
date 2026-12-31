/*
 * HTDC Dimmer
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
    definition(name:'HTDC Dimmer', namespace:'imdrewsf', author:'Andrew Peck') {
        capability 'Actuator'; capability 'Sensor'
        capability 'Switch'; capability 'SwitchLevel'
        attribute 'value','number'
        command 'setValue', [[name:'Value*',type:'NUMBER']]
        command 'selectFunction'
    }
}
void selectFunction() { parent.profileChildCommand(device.deviceNetworkId,'selectThis') }
void setValue(Number n) { parent.profileChildCommand(device.deviceNetworkId,'externalValue',n) }
void publishValue(BigDecimal n,Boolean force=false) {
    sendEvent(name:'value',value:n,isStateChange:force)
    sendEvent(name:'level',value:n.intValue(),unit:'%',isStateChange:force); sendEvent(name:'switch',value:n>0?'on':'off'); if (n>0) state.lastOn=n
}
void setLevel(Number n,Number duration=null) { setValue(n) }
void on() { setValue((state.lastOn ?: 100) as Number) }
void off() { setValue(0) }
