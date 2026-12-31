/*
 * HTDC Volume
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
    definition(name:'HTDC Volume', namespace:'imdrewsf', author:'Andrew Peck') {
        capability 'Actuator'; capability 'Sensor'
        capability 'AudioVolume'
        attribute 'value','number'
        command 'setValue', [[name:'Value*',type:'NUMBER']]
        command 'selectFunction'
    }
}
void selectFunction() { parent.profileChildCommand(device.deviceNetworkId,'selectThis') }
void setValue(Number n) { parent.profileChildCommand(device.deviceNetworkId,'externalValue',n) }
void publishValue(BigDecimal n,Boolean force=false) {
    sendEvent(name:'value',value:n,isStateChange:force)
    sendEvent(name:'volume',value:n.intValue(),unit:'%',isStateChange:force); sendEvent(name:'mute',value:n==0?'muted':'unmuted'); if (n>0) state.lastOn=n
}
void setVolume(Number n) { setValue(n) }
void volumeUp() { setValue(((device.currentValue('volume') ?: 0) as Number)+1) }
void volumeDown() { setValue(((device.currentValue('volume') ?: 0) as Number)-1) }
void mute() { setValue(0) }
void unmute() { setValue((state.lastOn ?: 30) as Number) }
