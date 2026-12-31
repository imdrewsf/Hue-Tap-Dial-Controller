/*
 * HTDC Color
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
    definition(name:'HTDC Color', namespace:'imdrewsf', author:'Andrew Peck') {
        capability 'Actuator'; capability 'Sensor'; capability 'ColorControl'
        attribute 'value','number'
        command 'setValue', [[name:'Value*',type:'NUMBER']]
        command 'selectFunction'
    }
}
void selectFunction() { parent.profileChildCommand(device.deviceNetworkId,'selectThis') }
void setValue(Number n) { parent.profileChildCommand(device.deviceNetworkId,'externalValue',n) }
void publishValue(BigDecimal n,Boolean force=false) {
    sendEvent(name:'value',value:n,isStateChange:force)
    String axis=parent.profileChildCommand(device.deviceNetworkId,'modeName')=='saturation'?'saturation':'hue'
    sendEvent(name:axis,value:n,unit:'%',isStateChange:force)
    if (device.currentValue('saturation')==null) sendEvent(name:'saturation',value:100)
    if (device.currentValue('hue')==null) sendEvent(name:'hue',value:0)
}
// Only the configured axis is an output; other axis is local metadata.
void setHue(Number n) { if (parent.profileChildCommand(device.deviceNetworkId,'modeName')=='hue') setValue(n); else sendEvent(name:'hue',value:n) }
void setSaturation(Number n) { if (parent.profileChildCommand(device.deviceNetworkId,'modeName')=='saturation') setValue(n); else sendEvent(name:'saturation',value:n) }
void setColor(Map c) {
    if (parent.profileChildCommand(device.deviceNetworkId,'modeName')=='hue') { if(c.saturation!=null) setSaturation(c.saturation); if(c.hue!=null) setHue(c.hue) }
    else { if(c.hue!=null) setHue(c.hue); if(c.saturation!=null) setSaturation(c.saturation) }
}
