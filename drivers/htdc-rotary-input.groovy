/*
 * HTDC Rotary Input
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
    definition(name:'HTDC Rotary Input', namespace:'imdrewsf', author:'Andrew Peck') {
        capability 'Sensor'; capability 'Actuator'; capability 'Initialize'
        capability 'PushableButton'; capability 'HoldableButton'; capability 'ReleasableButton'; capability 'DoubleTapableButton'
        attribute 'rotationDirection','string'; attribute 'rotationSteps','number'; attribute 'rotationDuration','number'
        attribute 'rotationDelta','number'; attribute 'rotationSpeed','number'; attribute 'rotationState','string'; attribute 'rotationAction','string'
        attribute 'activeFunction','string'; attribute 'activeProfileId','string'; attribute 'availableFunctions','string'
        attribute 'dialMode','enum',['active','locked','unassigned','incompatible','waiting']
        attribute 'unavailableFunctions','string'; attribute 'functionSelectionStatus','string'
        attribute 'ignoredRotationDelta','number'
        attribute 'rawButtonEvent','string'; attribute 'lastButton','number'; attribute 'buttonGesture','string'
        attribute 'controlledDeviceSet','string'; attribute 'controlledDeviceSetId','string'
        attribute 'activeTargetId','string'; attribute 'activeTarget','string'; attribute 'availableTargets','string'
        attribute 'activeProfileSetId','string'; attribute 'activeProfileSet','string'; attribute 'availableProfileSets','string'
        command 'selectProfileSet', [[name:'Profile set name or ID*',type:'STRING']]
        command 'selectTarget', [[name:'Device set name or ID*',type:'STRING']]
        command 'selectTargetAndLayout', [[name:'Device set name or ID*',type:'STRING'],[name:'Button layout name or ID*',type:'STRING']]
        command 'selectTemporaryLayout', [[name:'Button layout name or ID*',type:'STRING'],[name:'Inactivity seconds*',type:'NUMBER']]
        command 'selectTemporaryDeviceAndLayout', [[name:'Device set name or ID*',type:'STRING'],[name:'Button layout name or ID*',type:'STRING'],[name:'Inactivity seconds*',type:'NUMBER']]
        command 'selectFunction', [[name:'Profile name or ID*',type:'STRING']]
        command 'testClockwise', [[name:'Steps*',type:'NUMBER']]
        command 'testCounterclockwise', [[name:'Steps*',type:'NUMBER']]
        command 'testButtonReport', [[name:'Button number*',type:'NUMBER'],[name:'Hue event*',type:'ENUM',constraints:['initial_press','short_release','long_press','long_release','repeat','double_short_release']]]
    }
}
void installed() { initialize() }
void updated() { initialize() }
void initialize() {
    sendEvent(name:'numberOfButtons',value:4)
    markIdle()
    unschedule('markIdle');unschedule('finishRawRotation');unschedule('finishSelectionRefresh')
    state.rotationTimerArmed=false;state.rotationDeadline=null
    state.selectionRefreshDeadline=null;state.selectionRefreshWork=null
    unschedule('flushDueTaps')
    state.tapPending=[:]; state.buttonHeld=[:]; state.syntheticDouble=[:]
    restoreModeTimer()
}
void resetControllerState() {
    cancelModeTimeout()
    unschedule('finishSelectionRefresh'); state.selectionRefreshDeadline=null;state.selectionRefreshWork=null;state.selectionRefreshWork=null
    unschedule('flushDueTaps')
    state.tapPending=[:];state.buttonHeld=[:];state.syntheticDouble=[:]
    updateTargets('','','None');updateProfileSets('','','Default buttons')
    updateFunctions('','','None','');updateControlledSet('None','');markIdle()
}
void configureModePolicy(String action, Integer seconds, Integer doubleMs) {
    state.idlePolicy=action; state.idleSeconds=seconds; state.doubleMs=doubleMs
    sendEvent(name:'numberOfButtons',value:4)
}
void armModeTimeout(Integer seconds) {
    long deadline=now()+seconds*1000L
    state.modeDeadline=deadline
    if (state.modeTimerArmed!=true || deadline < ((state.modeScheduledFor ?: Long.MAX_VALUE) as Long)) {
        state.modeTimerArmed=true;state.modeScheduledFor=deadline
        runIn(seconds,'modeTimeout',[overwrite:true])
    }
}
void cancelModeTimeout() {
    if (state.modeDeadline!=null || state.modeTimerArmed==true) {
        state.modeDeadline=null;state.modeTimerArmed=false;unschedule('modeTimeout')
    }
}
void checkModeTimeout() {
    if (state.modeDeadline && (state.modeDeadline as Long)<=now()) modeTimeout()
}
void restoreModeTimer() {
    if (!state.modeDeadline) { state.modeTimerArmed=false;return }
    long remaining=(state.modeDeadline as Long)-now()
    if (remaining<=0) modeTimeout()
    else {
        state.modeTimerArmed=true;state.modeScheduledFor=state.modeDeadline
        runInMillis(Math.max(1L,remaining) as Integer,'modeTimeout',[overwrite:true])
    }
}
void modeTimeout() {
    if (!state.modeDeadline) { state.modeTimerArmed=false;return }
    long remaining=(state.modeDeadline as Long)-now()
    if (remaining>0) {
        state.modeTimerArmed=true;state.modeScheduledFor=state.modeDeadline
        runInMillis(remaining as Integer,'modeTimeout',[overwrite:true]); return
    }
    cancelModeTimeout()
    parent.modeTimeoutFromRaw(device.deviceNetworkId)
}
void reportRotation(Integer delta, Integer duration, String action) {
    changedEvent('rotationDirection',delta > 0 ? 'clockwise' : 'counterclockwise')
    sendEvent(name:'rotationDuration',value:duration,unit:'ms',isStateChange:true)
    sendEvent(name:'rotationSteps',value:Math.abs(delta),isStateChange:true)
    sendEvent(name:'rotationSpeed',value:duration > 0 ? Math.round(Math.abs(delta)*1000.0/duration) : 0,unit:'steps/s')
    sendEvent(name:'rotationAction',value:action,isStateChange:true)
    changedEvent('rotationState','rotating')
    sendEvent(name:'rotationDelta',value:delta,isStateChange:true)
    state.rotationDeadline=now()+650L
    if (state.rotationTimerArmed!=true) {
        state.rotationTimerArmed=true;runInMillis(650,'finishRawRotation',[overwrite:true])
    }
}
void reportIgnoredRotation(Integer delta) { sendEvent(name:'ignoredRotationDelta',value:delta,isStateChange:true) }
void finishRawRotation() {
    long remaining=((state.rotationDeadline ?: 0) as Long)-now()
    if (remaining>0) { runInMillis(remaining as Integer,'finishRawRotation',[overwrite:true]);return }
    markIdle()
}
void markIdle() {
    if (state.rotationTimerArmed==true) unschedule('finishRawRotation')
    state.rotationTimerArmed=false;state.rotationDeadline=null
    changedEvent('rotationState','idle')
}
void changedEvent(String name,value) {
    if (device.currentValue(name)?.toString()!=value?.toString()) sendEvent(name:name,value:value)
}
void updateFunctions(String options,String id,String name,String unavailable='') {
    updateFunctionOptions(options,unavailable);updateActiveFunction(id,name)
}
void updateFunctionOptions(String options,String unavailable) {
    changedEvent('availableFunctions',options);changedEvent('unavailableFunctions',unavailable)
}
void updateActiveFunction(String id,String name) {
    changedEvent('activeProfileId',id);changedEvent('activeFunction',name)
    changedEvent('dialMode',id=='__locked__'?'locked':(id=='__incompatible__'?'incompatible':(id=='__waiting__'?'waiting':(id?'active':'unassigned'))))
}
// Coalesce slow companion updates. A closely following button or turn
// extends the deadline without cancelling and recreating a scheduler job.
void requestSelectionRefresh() {
    state.selectionRefreshWork=null
    if (!state.selectionRefreshDeadline) {
        state.selectionRefreshDeadline=now()+1000L
        runInMillis(1000,'finishSelectionRefresh',[overwrite:true])
    } else touchSelectionRefresh()
}
void touchSelectionRefresh() {
    if (state.selectionRefreshDeadline) state.selectionRefreshDeadline=now()+1000L
}
void finishSelectionRefresh() {
    if (!state.selectionRefreshDeadline) return
    long remaining=(state.selectionRefreshDeadline as Long)-now()
    if (remaining>0) { runInMillis(remaining as Integer,'finishSelectionRefresh',[overwrite:true]);return }
    Map next=parent.deferredSelectionRefreshFromRaw(device.deviceNetworkId,state.selectionRefreshWork as Map)
    state.selectionRefreshWork=next
    if (next!=null) {
        state.selectionRefreshDeadline=now()+100L
        runInMillis(100,'finishSelectionRefresh',[overwrite:true])
    } else state.selectionRefreshDeadline=null
}
void reportFunctionSelection(String status) { sendEvent(name:'functionSelectionStatus',value:status,isStateChange:true) }
void updateTargets(String options,String id,String name) {
    changedEvent('availableTargets',options);updateTargetSelection(id,name)
}
void updateTargetSelection(String id,String name) {
    changedEvent('activeTargetId',id);changedEvent('activeTarget',name)
}
void updateProfileSets(String options,String id,String name) {
    changedEvent('availableProfileSets',options);updateLayoutSelection(id,name)
}
void updateLayoutSelection(String id,String name) {
    String old=device.currentValue('activeProfileSetId')?.toString()
    changedEvent('activeProfileSetId',id);changedEvent('activeProfileSet',name)
    if (old!=id) {
        layoutChild(old)?.setLayoutActive(false)
        layoutChild(id)?.setLayoutActive(true)
    }
}
def profileChild(String dni) { dni?.startsWith('htdc-profile-') ? getChildDevice(dni) : null }
def ensureProfileChild(String dni,String driver,String label) {
    if (!dni?.startsWith('htdc-profile-')) throw new IllegalArgumentException('Invalid profile device ID')
    def child=profileChild(dni) ?: addChildDevice('imdrewsf',driver,dni,[label:label,isComponent:true])
    if (child.label!=label) child.setLabel(label)
    child
}
void removeProfileChild(String dni) { if (profileChild(dni)) deleteChildDevice(dni) }
def profileChildCommand(String dni,String operation,value=null) {
    if (!profileChild(dni)) return null
    parent.companionCommandFromRaw(device.deviceNetworkId,dni,operation,value)
}
String layoutChildPrefix() { "${device.deviceNetworkId}-layout-".toString() }
String layoutChildDni(String slot) { layoutChildPrefix()+slot }
def layoutChild(String slot) {
    slot && (state.layoutChildSlots ?: []).contains(slot) ? getChildDevice(layoutChildDni(slot)) : null
}
void syncLayoutChildren(Map desired,String active,String policy) {
    state.primaryButtonReporting=policy in ['always','fallback','never']?policy:'always'
    List wanted=desired.keySet().collect { it.toString() }
    state.layoutChildSlots=wanted
    // Remove only layout children. Profile children have an independent lifecycle.
    (getChildDevices() ?: []).findAll { it.deviceNetworkId?.startsWith(layoutChildPrefix()) }.each { child ->
        String slot=child.deviceNetworkId.substring(layoutChildPrefix().length())
        if (!wanted.contains(slot)) {
            try { child.setLayoutActive(false);deleteChildDevice(child.deviceNetworkId) }
            catch (Exception ex) { log.warn "HTDC could not remove layout button controller: ${ex.message}" }
        }
    }
    desired.each { slot,name ->
        String id=slot.toString()
        String label="${device.label ?: device.name} · ${name}".toString()
        try {
            def child=getChildDevice(layoutChildDni(id)) ?: addChildDevice('imdrewsf','HTDC Layout Buttons',layoutChildDni(id),[label:label,isComponent:true])
            if (child.label!=label) child.setLabel(label)
            child.setLayoutActive(id==active)
        } catch (Exception ex) { log.warn "HTDC could not configure layout button controller: ${ex.message}" }
    }
}
String layoutSlotForChild(String dni) {
    if (!dni?.startsWith(layoutChildPrefix())) return null
    String slot=dni.substring(layoutChildPrefix().length())
    layoutChild(slot) ? slot : null
}
void loadLayoutFromChild(String dni) {
    String slot=layoutSlotForChild(dni)
    if (slot) selectProfileSet(slot)
}
void buttonFromLayoutChild(String dni,Integer n,String gesture) {
    String slot=layoutSlotForChild(dni)
    if (slot && slot==(device.currentValue('activeProfileSetId')?.toString() ?: '__global__')) emitGesture(n,gesture,'digital')
}
void selectProfileSet(String id) { parent.selectProfileSetFromRaw(device.deviceNetworkId,id) }
void selectTarget(String id) { parent.selectTargetFromRaw(device.deviceNetworkId,id) }
void selectTargetAndLayout(String target,String layout) { parent.selectTargetAndLayoutFromRaw(device.deviceNetworkId,target,layout) }
void updateControlledSet(String name,String id) { changedEvent('controlledDeviceSet',name); changedEvent('controlledDeviceSetId',id) }
void selectTemporaryLayout(String id,Number seconds) { parent.selectTemporaryLayoutFromRaw(device.deviceNetworkId,id,seconds?.intValue() ?: 15) }
void selectTemporaryDeviceAndLayout(String target,String layout,Number seconds) { parent.selectTemporaryPairFromRaw(device.deviceNetworkId,target,layout,seconds?.intValue() ?: 15) }
void selectFunction(String id) { parent.selectFromRaw(device.deviceNetworkId,id) }
Integer tapWindow() { Math.max(200,Math.min(2000,(state.doubleMs ?: 750) as Integer)) }
boolean validButton(Integer n) { n!=null && n>=1 && n<=4 }
void emitGesture(Integer n,String gesture, String source='physical') {
    if (!validButton(n)) return
    touchSelectionRefresh()
    // Capture the active layout before its action runs. Inheritance only
    // changes action resolution, not the device that owns the event.
    String slot=device.currentValue('activeProfileSetId')?.toString() ?: '__global__'
    def layout=layoutChild(slot)
    String policy=state.primaryButtonReporting ?: 'always'
    try { parent.buttonGestureFromRaw(device.deviceNetworkId,n,gesture) }
    catch (Exception ex) { log.warn "HTDC gesture selection failed: ${ex.message}" }
    if (layout) {
        try { layout.reportGesture(n,gesture,source) }
        catch (Exception ex) { log.warn "HTDC layout button event failed: ${ex.message}" }
    }
    // Keep diagnostic attributes regardless of routing policy.
    sendEvent(name:'lastButton',value:n,isStateChange:true)
    sendEvent(name:'buttonGesture',value:gesture,isStateChange:true)
    String attr=[push:'pushed',held:'held',released:'released',double:'doubleTapped'][gesture]
    if (attr && (policy=='always' || (policy=='fallback' && !layout))) sendEvent(name:attr,value:n,isStateChange:true,type:source)
}
void scheduleTaps() {
    Map p=state.tapPending ?: [:]
    if (!p) { unschedule('flushDueTaps');return }
    long next=p.values().collect { (it as Long)+tapWindow() }.min() as Long
    runInMillis(Math.max(1L,next-now()) as Integer,'flushDueTaps',[overwrite:true])
}
void flushDueTaps() { flushTaps(false) }
void commitPendingTaps() { if (state.tapPending) flushTaps(true) }
void flushTaps(boolean all) {
    Map p=state.tapPending ?: [:]
    long t=now()
    List due=p.keySet().toList().findAll { all || t-(p[it] as Long)>=tapWindow() }.sort { p[it] as Long }
    due.each { k -> p.remove(k) }
    state.tapPending=p
    scheduleTaps()
    due.each { k -> emitGesture(k.toString().toInteger(),'push') }
}
void clearTap(String k) {
    Map p=state.tapPending ?: [:]; p.remove(k); state.tapPending=p; scheduleTaps()
}
void recordShort(Integer n) {
    String k=n.toString(); long t=now()
    Map p=state.tapPending ?: [:]
    def prev=p[k]
    if (prev!=null && t-(prev as Long)<=tapWindow()) {
        p.remove(k); state.tapPending=p; scheduleTaps()
        Map d=state.syntheticDouble ?: [:]; d[k]=t; state.syntheticDouble=d
        emitGesture(n,'double')
    } else {
        // An overdue tap is a single even if the scheduler has not fired yet.
        p[k]=t; state.tapPending=p; scheduleTaps()
        if (prev!=null) emitGesture(n,'push')
    }
}
void reportButton(Integer n,String event) {
    if (!validButton(n) || !event) return
    touchSelectionRefresh()
    String k=n.toString()
    sendEvent(name:'rawButtonEvent',value:"${n}:${event}",isStateChange:true)
    Map h=state.buttonHeld ?: [:]
    switch(event) {
        case 'initial_press':
            // A different button starts a new gesture; commit older singles first.
            Map pending=state.tapPending ?: [:]
            List others=pending.keySet().toList().findAll { it!=k }.sort { pending[it] as Long }
            others.each { other -> clearTap(other.toString()); emitGesture(other.toString().toInteger(),'push') }
            h[k]=false; state.buttonHeld=h
            Map d=state.syntheticDouble ?: [:]; d.remove(k); state.syntheticDouble=d
            emitGesture(n,'initial'); break
        case 'long_press': case 'repeat':
            if (h[k]!=true) {
                // A prior completed short press is independent of this hold.
                Map p=state.tapPending ?: [:]
                if (p.containsKey(k)) { clearTap(k); emitGesture(n,'push') }
                h[k]=true; state.buttonHeld=h; emitGesture(n,'held')
            }
            break
        case 'short_release':
            boolean wasHeld=h[k]==true; h.remove(k); state.buttonHeld=h
            emitGesture(n,'released')
            if (!wasHeld) recordShort(n)
            break
        case 'long_release':
            if (h[k]!=true) {
                Map p=state.tapPending ?: [:]
                if (p.containsKey(k)) { clearTap(k); emitGesture(n,'push') }
                emitGesture(n,'held')
            }
            h.remove(k); state.buttonHeld=h; emitGesture(n,'released'); break
        case 'double_short_release':
            h.remove(k); state.buttonHeld=h; clearTap(k)
            Map nativeDoubles=state.syntheticDouble ?: [:]; def last=nativeDoubles.remove(k); state.syntheticDouble=nativeDoubles
            // Some bridges report a native double; avoid re-emitting a just-inferred double.
            if (last==null || now()-(last as Long)>tapWindow()) { emitGesture(n,'released'); emitGesture(n,'double') }
            break
    }
}
// Hubitat button capability commands simulate a completed gesture, not raw reports.
void push(Number n) { emitGesture(n as Integer,'push','digital') }
void hold(Number n) { emitGesture(n as Integer,'held','digital') }
void release(Number n) { emitGesture(n as Integer,'released','digital') }
void doubleTap(Number n) { emitGesture(n as Integer,'double','digital') }
void testButtonReport(Number n,String event) { reportButton(n as Integer,event) }
void testClockwise(Number n) { testMovement(Math.max(1,Math.min(1000,n as Integer))) }
void testCounterclockwise(Number n) { testMovement(-Math.max(1,Math.min(1000,n as Integer))) }
void testMovement(Integer n) {
    String dni = device.deviceNetworkId
    String rid = dni.substring(parent.prefix().length())
    parent.handleHueResource([type:'relative_rotary',id:rid,relative_rotary:[rotary_report:[action:'start',rotation:[direction:n>0?'clock_wise':'counter_clock_wise',steps:Math.abs(n),duration:400]]]])
}
