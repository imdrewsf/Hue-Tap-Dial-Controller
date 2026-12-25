/*
 * HTDC Bridge Listener
 * Hue Tap Dial Controller v0.5.23 beta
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

import groovy.json.JsonSlurper
metadata {
    definition(name: 'HTDC Bridge Listener', namespace: 'imdrewsf', author: 'Andrew Peck') {
        capability 'Initialize'; capability 'Refresh'; capability 'Actuator'
        attribute 'connectionStatus', 'string'
        command 'startListener'; command 'stopListener'
    }
}
void installed() { sendEvent(name:'connectionStatus', value:'disconnected') }
void updated() { initialize() }
void initialize() { if (parent?.connectionConfig()?.enabled) startListener(); else stopListener() }
void refresh() { startListener() }
void startListener() {
    Map cfg = parent?.connectionConfig()
    if (!cfg?.key || !cfg?.host || !cfg.enabled) { stopListener(); return }
    state.wanted = true; state.connected=false
    unschedule('retry'); unschedule('failed')
    sendEvent(name:'connectionStatus', value:'connecting')
    try {
        interfaces.eventStream.close()
        runIn(30, 'failed')
        interfaces.eventStream.connect("https://${cfg.host}/eventstream/clip/v2", [headers:['Accept':'text/event-stream','hue-application-key':cfg.key], rawData:true, pingInterval:10, readTimeout:0, ignoreSSLIssues:true])
    } catch (Exception ex) { failed() }
}
void stopListener() {
    state.wanted = false; state.connected=false; unschedule()
    try { interfaces.eventStream.close() } catch (Exception ignored) { }
    sendEvent(name:'connectionStatus',value:'disconnected')
}
void eventStreamStatus(String status) {
    if (!state.wanted) return
    if (status.startsWith('START:')) connected()
    else if (status.startsWith('STOP:') || status.startsWith('ERROR:')) { state.connected=false; runIn(8,'failed') }
}
void connected() {
    if (!state.wanted || state.connected==true) return
    state.connected=true
    unschedule('failed'); unschedule('retry'); state.delay = 4
    if (device.currentValue('connectionStatus') != 'connected') sendEvent(name:'connectionStatus',value:'connected')
}
void failed() {
    if (!state.wanted) return
    state.connected=false
    sendEvent(name:'connectionStatus',value:'disconnected')
    int delay = Math.min(300, (state.delay ?: 4) as Integer)
    state.delay = delay * 2
    runIn(delay,'retry')
}
void retry() { if (state.wanted) startListener() }
void parse(String message) {
    if (!state.wanted || !message) return
    connected()
    // Hubitat rawData delivers SSE messages; accept multiple frames or bare JSON as well.
    String text = message.trim()
    if (text.startsWith('[') || text.startsWith('{')) { consume(text); return }
    message.replace('\r\n','\n').split('\n\n').each { frame ->
        List lines = frame.split('\n').findAll { it.startsWith('data:') }.collect { it.substring(5).trim() }
        if (lines) consume(lines.join('\n'))
    }
}
void consume(String json) {
    try {
        def parsed = new JsonSlurper().parseText(json)
        List envelopes = parsed instanceof List ? parsed : [parsed]
        envelopes.each { envelope ->
            if (envelope.type == 'update') envelope.data?.each { resource ->
                if (resource.type in ['relative_rotary','button']) {
                    try { parent.handleHueResource(resource as Map) }
                    catch (Exception ex) { log.warn "HTDC dispatch failed for ${resource.type}: check application logs" }
                }
            }
        }
    } catch (Exception ex) { if (parent?.connectionConfig()?.debug) log.warn 'HTDC could not decode SSE frame.' }
}
