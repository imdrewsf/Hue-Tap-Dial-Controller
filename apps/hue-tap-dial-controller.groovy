/*
 * Hue Tap Dial Controller
 * Hue Tap Dial Controller v0.1.11 beta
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

definition(name: 'Hue Tap Dial Controller', namespace: 'imdrewsf', author: 'Andrew Peck',
    description: 'Use Hue Bridge rotary controls as universal Hubitat inputs.', category: 'Convenience', singleInstance: false)
preferences { page(name: 'mainPage') }

def mainPage() {
    dynamicPage(name: 'mainPage', title: 'Hue Tap Dial Controller · 0.1.11 beta', install: true, uninstall: true) {
        section('Hue Bridge (one parent instance per bridge)') {
            paragraph 'Independent Hue authorization; no CoCoHue code or credentials are used. Pair the Tap Dial with Hue first.'
            input 'bridgeHost', 'text', title: 'Hue Bridge IPv4 address', required: true, submitOnChange: true
            input 'authorize', 'button', title: 'Authorize (press the physical Hue link button first)'
            paragraph(state.notice ?: 'Not yet authorized.')
            if (state.key && state.authorizedHost == settings.bridgeHost?.trim()) {
                input 'discover', 'button', title: 'Discover / refresh rotary devices'
                paragraph "Discovered rotary devices: ${(state.dials ?: [:]).size()}"
                (state.dials ?: [:]).each { rid, entry -> paragraph "${entry.name} — ${entry.model ?: 'rotary device'}" }
                input 'enabled', 'bool', title: 'Enable event listener', defaultValue: true, submitOnChange: true
                input 'debugLogging', 'bool', title: 'Log incoming rotary and button reports', defaultValue: false, submitOnChange: true
                paragraph "Event stream: ${bridgeDevice()?.currentValue('connectionStatus') ?: 'Save this app to start'}"
                input 'reconnect', 'button', title: 'Reconnect event stream'
            }
        }
        section('Function profiles') {
            if (state.ready && (state.dials ?: [:])) {
                paragraph 'Create as many profiles of any function type as needed, each with its own name, targets, value and button gesture. Multiple dimmer or color profiles can share the same dial.'
                app(name: 'profiles', appName: 'Hue Tap Dial Function', namespace: 'imdrewsf', title: 'Add function profile', multiple: true)
                Map copies = [:]
                (childApps ?: []).findAll { it.canDuplicate() }.sort { it.id as Long }.each { pr ->
                    copies[pr.id.toString()] = profileOption(pr)
                }
                if (copies) {
                    input 'duplicateSource', 'enum', title: 'Profile to duplicate', options: copies, required: false, submitOnChange: true
                    if (copies.containsKey(settings.duplicateSource?.toString())) {
                        input 'duplicateProfile', 'button', title: 'Duplicate selected profile'
                        paragraph 'The copy starts paused, with no button or default assignment. Open it, review its targets, give it a name and unpause when ready.'
                    }
                }
                if (state.copyNotice) paragraph state.copyNotice
            } else { paragraph 'Authorize, discover, then select Done. Reopen this app to add functions.' }
        }
        (state.dials ?: [:]).each { rid, entry ->
            section("${entry.name} — profile sets (optional)") {
                paragraph 'Profile sets change the functions assigned to buttons. Create function profiles first, then reuse them in any set. Individual profile button assignments remain global.'
                input "profileSetCount_${rid}", 'number', title:'Number of profile sets (0–16)', range:'0..16', defaultValue:0, required:true, submitOnChange:true
                Map profileChoices = ['0':'No assignment']
                profilesFor(rid).each { pr -> profileChoices[pr.id.toString()] = profileOption(pr) }
                profileSetSlots(rid).each { slot ->
                    String k = "${rid}_${slot}"
                    input "profileSetName_${k}", 'text', title:"Profile set ${slot} name", required:false, submitOnChange:true
                    String name = profileSetLabel(rid,slot)
                    input "profileSetButton_${k}", 'enum', title:"Button to select ${name} (optional)", options:buttonOptions(), defaultValue:'0', submitOnChange:true
                    if (profileSetButton(rid,slot)>0) input "profileSetGesture_${k}", 'enum', title:"Gesture to select ${name}", options:gestureOptions(), defaultValue:'double', required:true, submitOnChange:true
                    input "profileSetMapCount_${k}", 'number', title:"${name}: number of button mappings (0–20)", range:'0..20', defaultValue:0, required:true, submitOnChange:true
                    profileSetRows(rid,slot).each { row ->
                        String m = "${k}_${row}"
                        input "profileSetMapButton_${m}", 'enum', title:"${name} mapping ${row}: button", options:buttonOptions(), defaultValue:'0', submitOnChange:true
                        if (profileSetMapButton(rid,slot,row)>0) {
                            input "profileSetMapGesture_${m}", 'enum', title:'Button gesture', options:gestureOptions(), defaultValue:'push', required:true, submitOnChange:true
                            Map choices = profileChoices + [:]
                            String saved = profileSetMapProfile(rid,slot,row)
                            if (saved && !choices.containsKey(saved)) choices[saved] = "Unavailable profile #${saved}"
                            input "profileSetMapProfile_${m}", 'enum', title:'Function profile to select', options:choices, defaultValue:'0', required:true, submitOnChange:true
                        }
                    }
                    Map defaults = ['__auto__':'Automatic (preferred or first compatible mapped profile)','__none__':'None (wait for function selection)']
                    profileSetMemberIds(rid,slot).each { id -> defaults[id] = profileChoices[id] ?: "Unavailable profile #${id}" }
                    String savedDefault = settings["profileSetDefault_${k}"]?.toString()
                    if (savedDefault && !defaults.containsKey(savedDefault)) defaults[savedDefault] = "Unavailable or unmapped profile #${savedDefault}"
                    input "profileSetDefault_${k}", 'enum', title:"${name}: default function", options:defaults, defaultValue:'__auto__', required:true, submitOnChange:true
                    input "profileSetActivation_${k}", 'enum', title:"When ${name} becomes active", options:[retain:'Keep current mapped function if compatible, otherwise select default','default':'Select default function',wait:'Disable rotation until a function is selected'], defaultValue:'retain', required:true, submitOnChange:true
                    Map dup = profileSetMappings(rid,slot).groupBy { "${it.button}:${it.gesture}" }
                    dup.findAll { key, vals -> vals.size()>1 }.each { key, vals -> paragraph "Warning: duplicate ${name} mapping ${key}; first mapping wins." }
                }
                if (profileSetSlots(rid)) {
                    input "defaultProfileSet_${rid}", 'enum', title:'Default profile set (when no valid selection exists)', options:profileSetOptions(rid), defaultValue:'__global__', required:true, submitOnChange:true
                    paragraph "Active profile set: ${profileSetLabel(rid,selectedProfileSet(rid))}"
                    paragraph 'A set mapping overrides the global mapping for that gesture, even when the mapped profile is unavailable. Unmapped gestures use global assignments. Set changes do not unlock an inactivity-locked dial.'
                    Map dup = profileSetSlots(rid).findAll { profileSetButton(rid,it)>0 }.groupBy { "${profileSetButton(rid,it)}:${profileSetGesture(rid,it)}" }
                    dup.findAll { key, vals -> vals.size()>1 }.each { key, vals -> paragraph "Warning: duplicate profile set selection gesture ${key}; lowest set number wins." }
                }
            }
            section("${entry.name} — shared device selection (optional)") {
                paragraph 'Create named target sets once, then opt individual function profiles into Shared selected target. Fixed-target profiles are unaffected.'
                input "targetCount_${rid}", 'number', title:'Number of selectable target sets (0–16)', range:'0..16', defaultValue:0, required:true, submitOnChange:true
                targetSlots(rid).each { slot ->
                    String k = "${rid}_${slot}"
                    input "targetName_${k}", 'text', title:"Target ${slot} name", required:false, submitOnChange:true
                    input targetSettingKey(rid,slot), 'capability.*', title:"${targetLabel(rid,slot)} devices", multiple:true, required:false, submitOnChange:true, showFilter:true
                    if (slotDevices(rid,slot)) {
                        Map refs=['__auto__':'Automatic (first compatible device)']
                        slotDevices(rid,slot).each { t -> refs[t.id.toString()]=t.displayName }
                        input targetReferenceSettingKey(rid,slot), 'enum', title:"${targetLabel(rid,slot)} synchronization reference (optional)", options:refs, defaultValue:'__auto__', required:false, submitOnChange:true
                        paragraph 'Used by shared profiles with synchronization enabled. If the preferred device is not compatible with the active function or does not expose its synchronization attribute, the first compatible device exposing that attribute is used instead.'
                    }
                    if (profileSetSlots(rid)) {
                        Map links = ['__keep__':'Keep current profile set'] + profileSetOptions(rid)
                        input "targetProfileSet_${k}", 'enum', title:"Profile set to activate with ${targetLabel(rid,slot)}", options:links, defaultValue:'__keep__', required:false, submitOnChange:true
                    }
                    input "targetButton_${k}", 'enum', title:"Button to select ${targetLabel(rid,slot)}", options:['0':'None','1':'Button 1','2':'Button 2','3':'Button 3','4':'Button 4'], defaultValue:'0', submitOnChange:true
                    if (targetButton(rid,slot)>0) input "targetGesture_${k}", 'enum', title:'Target selection gesture', options:[initial:'Immediate press',push:'Single push',held:'Long press / hold',double:'Double tap',released:'Release'], defaultValue:'push', required:true
                    if (!slotDevices(rid,slot)) paragraph 'No valid devices in this set; it cannot be selected.'
                }
                Map opts=targetOptions(rid)
                if (opts) {
                    input "defaultTarget_${rid}", 'enum', title:'Default target set (used when no valid target is selected)', options:opts, required:false, submitOnChange:true
                    paragraph "Selected target: ${opts[selectedTarget(rid)] ?: 'None'}"
                    paragraph 'Target-only gestures retain a compatible function unless an associated profile set changes it. They never unlock an inactivity-locked dial. The target is selected first, then the profile set, then the function. Idle timeout changes only the function.'
                    paragraph 'Single push, long press and double tap are mutually exclusive. Immediate press and release can also occur during long presses or double taps.'
                    Map mappings=targetSlots(rid).findAll { targetButton(rid,it)>0 && slotDevices(rid,it) }.groupBy { "${targetButton(rid,it)}:${targetGesture(rid,it)}" }
                    mappings.findAll { key, vals -> vals.size()>1 }.each { key, vals -> paragraph "Warning: duplicate target gesture ${key}; lowest target number wins." }
                }
            }
            section("${entry.name} — dial mode and buttons") {
                String k = "idleAction_${rid}"
                input k, 'enum', title: 'After rotary inactivity', options:[keep:'Keep current function',revert:'Return to default function',lock:'Disable rotary until a function is selected'], defaultValue:'keep', required:true, submitOnChange:true
                if (idleAction(rid) != 'keep') {
                    input "idleSeconds_${rid}", 'number', title:'Inactivity timeout (seconds)', range:'1..86400', defaultValue:15, required:true
                    paragraph 'The timer starts when a mode is selected and restarts on every accepted rotary report. Other button events do not restart it.'
                }
                if (idleAction(rid) != 'lock') {
                    Map choices = ['__auto__':'Use compatible profile marked default (otherwise first compatible profile)']
                    profilesFor(rid).each { pr -> choices[pr.id.toString()] = profileOption(pr) + (pr.availableForTarget() ? '' : ' (unavailable for current target)') }
                    input "defaultId_${rid}", 'enum', title:'Default profile (specific device/function)', options:choices, defaultValue:'__auto__', required:true, submitOnChange:true
                    if (profileSetSlots(rid)) paragraph 'The selected profile set has its own default and takes priority over this global default.'
                    paragraph "Resolved default: ${defaultProfileFor(rid)?.profileName() ?: 'None compatible'}"
                    if (!defaultProfileFor(rid) && profilesFor(rid)) paragraph 'A configured default that is incompatible with the current target will leave the dial waiting for a compatible function.'
                    if (idleAction(rid) == 'keep') paragraph 'Used when there is no active profile. Does not interrupt an already selected profile.'
                    String savedId = settings["defaultId_${rid}"]?.toString()
                    if (savedId && savedId != '__auto__' && !choices.containsKey(savedId)) paragraph 'Warning: selected default is paused, missing, or not configured. Select an enabled profile; automatic fallback is in use.' 
                }
                if (idleAction(rid) == 'lock') paragraph 'Starts locked when this policy is first applied. A mode gesture or Select Function unlocks it. Normal rotary events and profile output are suppressed while locked; all button events remain available.'
                input "doubleMs_${rid}", 'number', title:'Double-tap recognition window (ms)', range:'200..2000', defaultValue:750, required:true
                paragraph 'Single push is reported after a short release and the double-tap window. A rotation after release commits a pending single push immediately. Hold and double tap do not also produce a single push. Immediate press is available separately for mode assignment.'
                def raw = rawDevice(rid)
                paragraph "Active function: ${raw?.currentValue('activeFunction') ?: 'None'}; mode: ${raw?.currentValue('dialMode') ?: 'Not initialized'}"
                List unavailable = profilesFor(rid).findAll { !it.availableForTarget() }
                if (unavailable) paragraph "Unavailable for selected target: ${unavailable.collect { it.profileName() }.join(', ')}"
                if (raw?.currentValue('functionSelectionStatus')) paragraph "Last function selection: ${raw.currentValue('functionSelectionStatus')}"
                List mapped = profilesFor(rid).findAll { it.selectionButton() > 0 }
                if (mapped) {
                    paragraph 'Global button assignments (individual profiles):'
                    mapped.sort { it.selectionButton() }.each { pr -> paragraph "Button ${pr.selectionButton()} · ${pr.selectionGestureLabel()} → ${profileOption(pr)}${pr.availableForTarget() ? '' : ' (currently unavailable)'}" }
                } else paragraph 'No button assignments configured.'
                Map groups = mapped.groupBy { "${it.selectionButton()}:${it.selectionGesture()}" }
                groups.findAll { key, vals -> vals.size() > 1 }.each { key, vals -> paragraph "Warning: duplicate gesture mapping ${key}: ${vals.collect { it.profileName() }.join(', ')}. Lowest compatible profile ID wins." }
                if (idleAction(rid) == 'lock' && !mapped && !profileSetSlots(rid)) paragraph 'Warning: no button gesture selects a function. Use Select Function on a virtual profile or raw device, or configure a button assignment.'
            }
        }
        section('Diagnostics') {
            paragraph 'Each discovered dial gets a raw input device. Use the raw input device in Rule Machine or Button Controller for four physical buttons (pushed, held, released, doubleTapped). Raw rotation attributes are suppressed while locked or waiting for a function. Keep debug logging off except during testing.'
            label title: 'Name this bridge instance', required: false
        }
    }
}

def installed() { state.ready = true; initialize() }
def updated() { state.ready = true; initialize() }
def uninstalled() { unsubscribe(); (state.dials ?: [:]).keySet().each { rid -> rawDevice(rid.toString())?.cancelModeTimeout() }; bridgeDevice()?.stopListener() }
String prefix() { "htdc-${app.id}-" }
def bridgeDevice() { getChildDevice(prefix() + 'bridge') }
boolean validHost() {
    String h = settings.bridgeHost?.trim()
    if (!h || !(h ==~ /\d{1,3}(\.\d{1,3}){3}/)) return false
    return h.tokenize('.').every { it.toInteger() <= 255 }
}
Map connectionConfig() {
    [host: settings.bridgeHost?.trim(), key: state.authorizedHost == settings.bridgeHost?.trim() ? state.key : null,
     enabled: settings.enabled != false, debug: settings.debugLogging == true]
}
def appButtonHandler(String name) {
    switch(name) {
        case 'authorize': authorizeBridge(); break
        case 'discover': discoverDials(); break
        case 'reconnect': if (state.ready) initialize(); break
        case 'duplicateProfile': duplicateProfile(); break
    }
}
String profileOption(pr) { "${pr.profileName()} — ${pr.functionTypeLabel()} [#${pr.id}]".toString() }
void duplicateProfile() {
    def source = (childApps ?: []).find { it.id.toString() == settings.duplicateSource?.toString() }
    if (!source || !source.canDuplicate()) { state.copyNotice = 'Select an existing configured profile to duplicate.'; return }
    def copy = null
    try {
        String base = source.profileName() + ' (copy)'
        String name = base
        List names = (childApps ?: []).collect { it.profileName().toLowerCase() }
        int n = 2
        while (names.contains(name.toLowerCase())) { name = "${base} ${n}"; n++ }
        Map config = source.duplicateConfiguration()
        copy = addChildApp('imdrewsf', 'Hue Tap Dial Function', name)
        if (!copy) throw new IllegalStateException('Hub did not return a child app')
        String result = copy.importDuplicate(config, name)
        state.copyNotice = "Created ${name}. ${result} Open the new profile and select Done after reviewing and unpausing it."
    } catch (Exception ex) {
        state.copyNotice = 'Could not complete duplication. ' + (copy ? 'An incomplete child may exist; review or remove it before retrying. ' : '') + (ex.message ?: '')
        log.warn "HTDC profile duplication failed: ${ex.message}"
    }
}
void authorizeBridge() {
    if (!validHost()) { state.notice = 'Enter a valid IPv4 address.'; return }
    String host = settings.bridgeHost.trim()
    String newKey = null
    String result = 'Authorization failed. Press the Hue link button and retry.'
    try {
        httpPost([uri: "https://${host}", path: '/api', contentType: 'application/json', requestContentType: 'application/json',
                  body: [devicetype: "htdc#hubitat-${app.id}"], ignoreSSLIssues: true, timeout: 10]) { resp ->
            newKey = resp.data?.find { it.success?.username }?.success?.username
            if (newKey) result = 'Authorized. Select Discover / refresh rotary devices.'
            else if (resp.data instanceof List) result = resp.data.find { it.error }?.error?.description ?: result
        }
    } catch (Exception ex) { result = 'Could not reach Hue authorization endpoint. Check IP, firmware and network.' }
    if (newKey) {
        if (state.authorizedHost != host) { state.dials = [:]; state.buttons = [:] }
        state.key = newKey; state.authorizedHost = host
    }
    state.notice = result
}
void discoverDials() {
    Map cfg = connectionConfig()
    if (!validHost() || !cfg.key) { state.notice = 'Authorize this bridge first.'; return }
    try {
        List resources = []
        httpGet([uri: "https://${cfg.host}", path: '/clip/v2/resource', headers: ['hue-application-key': cfg.key],
                 contentType: 'application/json', ignoreSSLIssues: true, timeout: 15]) { resp ->
            if (resp.data?.errors) { resources = null; return }
            resources = resp.data?.data ?: []
        }
        if (resources == null) { state.notice = 'Hue rejected the discovery request. Reauthorize if needed.'; return }
        Map dials = [:]; Map buttons = [:]; Map devices = [:]
        resources.findAll { it.type == 'device' }.each { devices[it.id.toString()] = it }
        resources.findAll { it.type == 'relative_rotary' && it.owner?.rid }.each { r ->
            def owner = devices[r.owner.rid.toString()]
            dials[r.id.toString()] = [name: (owner?.metadata?.name ?: r.id).toString(), owner: r.owner.rid.toString(), model: owner?.product_data?.model_id?.toString()]
        }
        resources.findAll { it.type == 'button' && it.owner?.rid && it.metadata?.control_id != null }.each { b ->
            dials.each { rid, dial ->
                if (dial.owner == b.owner.rid.toString()) buttons[b.id.toString()] = [dial: rid, number: b.metadata.control_id as Integer]
            }
        }
        state.dials = dials; state.buttons = buttons
        state.notice = "Discovered ${dials.size()} rotary device(s). Existing profiles are retained."
        if (state.ready) initialize()
    } catch (Exception ex) { state.notice = 'Discovery failed. Verify authorization and bridge availability; existing devices were retained.'; log.warn 'HTDC discovery failed (credentials omitted).' }
}
void initialize() {
    Map cfg = connectionConfig()
    if (!validHost() || !cfg.key || !cfg.enabled) { unsubscribe('dynamicTargetEvent'); bridgeDevice()?.stopListener(); return }
    def b = bridgeDevice() ?: addChildDevice('imdrewsf', 'HTDC Bridge Listener', prefix()+'bridge', [label: "${app.label ?: 'Hue Tap Dial'} listener", isComponent: false])
    (state.dials ?: [:]).each { rid, entry ->
        if (!rawDevice(rid)) addChildDevice('imdrewsf', 'HTDC Rotary Input', prefix()+rid, [label: "${entry.name} · Rotary input", isComponent: false])
        configureTargetSelection(rid.toString())
        configureProfileSetSelection(rid.toString())
        configureDial(rid.toString())
    }
    configureTargetSubscriptions()
    b.startListener()
}
Map dialOptions() { (state.dials ?: [:]).collectEntries { rid, d -> [(rid): "${d.name} (${rid.take(8)})".toString()] } }
def rawDevice(String rid) { getChildDevice(prefix()+rid) }
List profilesFor(String rid) { (childApps ?: []).findAll { it.getDialId() == rid && it.profileEnabled() }.sort { it.id as Long } }
String idleAction(String rid) {
    String action = settings["idleAction_${rid}"]?.toString() ?: 'keep'
    action in ['keep','revert','lock'] ? action : 'keep'
}
Integer idleSeconds(String rid) { Math.max(1, Math.min(86400, (settings["idleSeconds_${rid}"] ?: 15) as Integer)) }
Integer doubleWindow(String rid) { Math.max(200, Math.min(2000, (settings["doubleMs_${rid}"] ?: 750) as Integer)) }
def defaultProfileFor(String rid) {
    String setId = selectedProfileSet(rid)
    if (setId != '__global__') return defaultForProfileSet(rid,setId)
    List p = profilesFor(rid)
    String id = settings["defaultId_${rid}"]?.toString()
    def explicit = p.find { it.id.toString() == id }
    // An explicitly selected default must not silently control a different property.
    if (explicit) return explicit.availableForTarget() ? explicit : null
    List available = p.findAll { it.availableForTarget() }
    available.find { it.isDefaultProfile() } ?: available.find { true }
}
String dialIdFromDni(String dni) { dni?.startsWith(prefix()) ? dni.substring(prefix().length()) : null }
boolean dialLocked(String rid) { rawDevice(rid)?.currentValue('activeProfileId')?.toString() == '__locked__' }
boolean dialIncompatible(String rid) { rawDevice(rid)?.currentValue('activeProfileId')?.toString() == '__incompatible__' }
boolean dialWaiting(String rid) { rawDevice(rid)?.currentValue('activeProfileId')?.toString() == '__waiting__' }
def activeProfile(String rid) {
    String selected = rawDevice(rid)?.currentValue('activeProfileId')?.toString()
    if (selected in ['__locked__','__incompatible__','__waiting__']) return null
    def found = profilesFor(rid).find { it.id.toString() == selected }
    if (found) return found.availableForTarget() ? found : null
    if (idleAction(rid) == 'lock') return null
    return defaultProfileFor(rid)
}
void publishSelection(String rid, selected, boolean locked=false, boolean incompatible=false, boolean waiting=false) {
    def raw = rawDevice(rid); if (!raw) return
    List p = profilesFor(rid)
    List available = []; List unavailable = []
    p.each { pr -> if (pr.availableForTarget()) available << pr; else unavailable << pr }
    String id = locked ? '__locked__' : (waiting ? '__waiting__' : (incompatible ? '__incompatible__' : (selected?.id?.toString() ?: '')))
    String name = (locked || waiting) ? 'Disabled — select function' : (incompatible ? 'Disabled — select compatible function' : (selected?.profileName() ?: 'None'))
    raw.updateFunctions(available.collect { "${it.id}: ${it.profileName()}" }.join(' | '), id, name, unavailable.collect { "${it.id}: ${it.profileName()}" }.join(' | '))
}
void blockIncompatible(String rid, String reason) {
    def raw = rawDevice(rid); if (!raw) return
    raw.cancelModeTimeout()
    publishSelection(rid,null,false,true)
    raw.markIdle()
    raw.reportFunctionSelection(reason)
}
void refreshActive(String rid) {
    def raw = rawDevice(rid); if (!raw) return
    String stored=raw.currentValue('activeProfileId')?.toString()
    def configured=profilesFor(rid).find { it.id.toString()==stored }
    // A deliberately blocked selection remains blocked until a valid mode is chosen.
    if (dialWaiting(rid)) { publishSelection(rid,null,false,false,true); return }
    if (dialIncompatible(rid)) { publishSelection(rid,null,false,true); return }
    if (configured && !configured.availableForTarget()) {
        configured.discardPendingRotation()
        blockIncompatible(rid,"${configured.profileName()} is unavailable for selected target.")
        return
    }
    def selected = activeProfile(rid)
    boolean lock = !selected && idleAction(rid) == 'lock'
    // Switching away from lock policy must not leave the sentinel active.
    if (dialLocked(rid) && idleAction(rid) != 'lock') selected = defaultProfileFor(rid)
    if (!selected && !lock && profilesFor(rid)) {
        blockIncompatible(rid,'No compatible default function. Select a compatible function.')
        return
    }
    publishSelection(rid, selected, lock)
    if (!selected) raw.cancelModeTimeout()
}
void configureDial(String rid) {
    def raw = rawDevice(rid); if (!raw) return
    String action = idleAction(rid)
    Map saved = state.dialPolicies ?: [:]
    Map previous = saved[rid] ?: [:]
    String defaultId = settings["defaultId_${rid}"]?.toString() ?: '__auto__'
    boolean changed = previous.action != action
    saved[rid] = [action:action, defaultId:defaultId]; state.dialPolicies = saved
    raw.configureModePolicy(action, idleSeconds(rid), doubleWindow(rid))
    if (changed && action == 'lock') lockDial(rid)
    else if (action == 'revert' && (changed || previous.defaultId != defaultId) && !dialWaiting(rid)) revertDial(rid)
    else refreshActive(rid)
    raw.checkModeTimeout()
}
void profileChanged(String rid) { if (rid) refreshActive(rid) }
// Shared target sets use the parent app's authorized device selections. Slot IDs
// are stable numbers; labels can change without changing the assignment.
List targetSlots(String rid) {
    int count=Math.max(0,Math.min(16,(settings["targetCount_${rid}"] ?: 0) as Integer))
    count>0 ? (1..count).collect { it.toString() } : []
}
String targetLabel(String rid,String slot) { settings["targetName_${rid}_${slot}"]?.toString()?.trim() ?: "Target ${slot}".toString() }
// Preserve exactly the previous selection field for upgraded sensor-category
// slots; both legacy keys now use an unrestricted picker. Never merge dormant
// selections from the other old category, which may contain stale devices.
String targetSettingKey(String rid,String slot) {
    String k="${rid}_${slot}"
    List legacy = state.legacySensorTargetKeys ?: []
    if (settings["targetPicker_${k}"]=='sensor' && !legacy.contains(k)) {
        legacy << k; state.legacySensorTargetKeys=legacy
    }
    legacy.contains(k) ? "targetSensors_${k}".toString() : "targetDevices_${k}".toString()
}
List slotDevices(String rid,String slot) {
    if (!targetSlots(rid).contains(slot)) return []
    def selected=settings[targetSettingKey(rid,slot)]
    (selected ?: []).findAll { it && !it.deviceNetworkId?.startsWith('htdc-') }.unique { it.id.toString() }
}
Map targetOptions(String rid) { targetSlots(rid).findAll { slotDevices(rid,it) }.collectEntries { [(it):targetLabel(rid,it)] } }
Integer targetButton(String rid,String slot) { (settings["targetButton_${rid}_${slot}"] ?: '0') as Integer }
String targetGesture(String rid,String slot) { settings["targetGesture_${rid}_${slot}"]?.toString() ?: 'push' }
String selectedTarget(String rid) {
    Map opts=targetOptions(rid)
    String saved=rawDevice(rid)?.currentValue('activeTargetId')?.toString()
    String preferred=settings["defaultTarget_${rid}"]?.toString()
    opts.containsKey(saved) ? saved : (opts.containsKey(preferred) ? preferred : (opts.keySet().find { true } ?: '').toString())
}
List selectedTargetDevices(String rid) { slotDevices(rid,selectedTarget(rid)) }
// The preference belongs to a dial and set, not to an individual function.
String targetReferenceSettingKey(String rid,String slot) { "targetReference_${rid}_${slot}".toString() }
String selectedTargetReferenceId(String rid) {
    String slot=selectedTarget(rid)
    if (!slot) return null
    String preferred=settings[targetReferenceSettingKey(rid,slot)]?.toString()
    if (!preferred || preferred=='__auto__') return null
    // Ignore stale selections after devices are removed or a set becomes empty.
    slotDevices(rid,slot).any { it.id.toString()==preferred } ? preferred : null
}
String selectedTargetKey(String rid) {
    String slot=selectedTarget(rid)
    slot ? "${slot}:${slotDevices(rid,slot).collect { it.id.toString() }.sort().join(',')}".toString() : ''
}
void publishTarget(String rid,String slot) {
    rawDevice(rid)?.updateTargets(targetOptions(rid).collect { id,name -> "${id}: ${name}" }.join(' | '),slot ?: '',slot ? targetLabel(rid,slot) : 'None')
}
void configureTargetSelection(String rid) {
    publishTarget(rid,selectedTarget(rid))
    profilesFor(rid).findAll { it.usesSharedTarget() }.each { pr -> pr.sharedTargetChanged() }
}

// Profile sets are independent of target selection and child app configuration.
// Each mapping references a stable child ID, never rewrites global assignments.
Map buttonOptions() { ['0':'None','1':'Button 1','2':'Button 2','3':'Button 3','4':'Button 4'] }
Map gestureOptions() { [initial:'Immediate press',push:'Single push',held:'Long press / hold',double:'Double tap',released:'Release'] }
List profileSetSlots(String rid) {
    int count=Math.max(0,Math.min(16,(settings["profileSetCount_${rid}"] ?: 0) as Integer))
    count>0 ? (1..count).collect { it.toString() } : []
}
String profileSetLabel(String rid,String slot) {
    slot=='__global__' ? 'Global assignments' : (settings["profileSetName_${rid}_${slot}"]?.toString()?.trim() ?: "Profile set ${slot}".toString())
}
Map profileSetOptions(String rid) {
    Map opts=['__global__':'Global assignments']
    profileSetSlots(rid).each { slot -> opts[slot]=profileSetLabel(rid,slot) }
    opts
}
Integer profileSetButton(String rid,String slot) { (settings["profileSetButton_${rid}_${slot}"] ?: '0') as Integer }
String profileSetGesture(String rid,String slot) { settings["profileSetGesture_${rid}_${slot}"]?.toString() ?: 'double' }
List profileSetRows(String rid,String slot) {
    int count=Math.max(0,Math.min(20,(settings["profileSetMapCount_${rid}_${slot}"] ?: 0) as Integer))
    count>0 ? (1..count).collect { it.toString() } : []
}
Integer profileSetMapButton(String rid,String slot,String row) { (settings["profileSetMapButton_${rid}_${slot}_${row}"] ?: '0') as Integer }
String profileSetMapGesture(String rid,String slot,String row) { settings["profileSetMapGesture_${rid}_${slot}_${row}"]?.toString() ?: 'push' }
String profileSetMapProfile(String rid,String slot,String row) { settings["profileSetMapProfile_${rid}_${slot}_${row}"]?.toString() ?: '0' }
List profileSetMappings(String rid,String slot) {
    if (!profileSetSlots(rid).contains(slot)) return []
    profileSetRows(rid,slot).collect { row ->
        [row:row,button:profileSetMapButton(rid,slot,row),gesture:profileSetMapGesture(rid,slot,row),profile:profileSetMapProfile(rid,slot,row)]
    }.findAll { it.button in (1..4) && it.profile!='0' }
}
List profileSetMemberIds(String rid,String slot) {
    // Only the first assigned row for each gesture is effective.
    profileSetMappings(rid,slot).unique { "${it.button}:${it.gesture}".toString() }.collect { it.profile }.unique()
}
String targetProfileSet(String rid,String target) {
    if (!profileSetSlots(rid) || !target) return null
    String slot=settings["targetProfileSet_${rid}_${target}"]?.toString()
    profileSetOptions(rid).containsKey(slot) ? slot : null
}
String defaultProfileSet(String rid) {
    String slot=settings["defaultProfileSet_${rid}"]?.toString()
    profileSetOptions(rid).containsKey(slot) ? slot : '__global__'
}
String selectedProfileSet(String rid) {
    Map opts=profileSetOptions(rid)
    String saved=rawDevice(rid)?.currentValue('activeProfileSetId')?.toString()
    opts.containsKey(saved) ? saved : (targetProfileSet(rid,selectedTarget(rid)) ?: defaultProfileSet(rid))
}
def defaultForProfileSet(String rid,String slot) {
    List members=profileSetMemberIds(rid,slot)
    List p=members.collect { id -> profilesFor(rid).find { it.id.toString()==id } }.findAll { it }
    String requested=settings["profileSetDefault_${rid}_${slot}"]?.toString() ?: '__auto__'
    // Explicit defaults never silently switch to a different function.
    if (requested=='__none__') return null
    if (requested!='__auto__') return p.find { it.id.toString()==requested && it.availableForTarget() }
    List available=p.findAll { it.availableForTarget() }
    available.find { it.isDefaultProfile() } ?: available.find { true }
}
void publishProfileSet(String rid,String slot) {
    def raw=rawDevice(rid); if (!raw) return
    Map opts=profileSetOptions(rid)
    raw.updateProfileSets(opts.collect { id,name -> "${id}: ${name}" }.join(' | '),slot,opts[slot] ?: 'Global assignments')
}
void waitForProfileSetFunction(String rid,String reason) {
    def raw=rawDevice(rid); if (!raw) return
    raw.cancelModeTimeout()
    publishSelection(rid,null,false,false,true)
    raw.markIdle()
    raw.reportFunctionSelection(reason)
}
void activateProfileSet(String rid,String slot) {
    def raw=rawDevice(rid); if (!raw || !profileSetOptions(rid).containsKey(slot)) return
    String previous=raw.currentValue('activeProfileSetId')?.toString()
    if (previous==slot) { publishProfileSet(rid,slot); refreshActive(rid); return }
    String oldId=raw.currentValue('activeProfileId')?.toString()
    def old=profilesFor(rid).find { it.id.toString()==oldId }
    boolean locked=dialLocked(rid)
    publishProfileSet(rid,slot)
    if (locked) { publishSelection(rid,null,true); return }
    // Returning to global assignments preserves a compatible active function.
    if (slot=='__global__') {
        if (dialWaiting(rid) && !profileSetSlots(rid)) publishSelection(rid,null)
        refreshActive(rid)
        return
    }
    String policy=settings["profileSetActivation_${rid}_${slot}"]?.toString() ?: 'retain'
    if (policy=='retain' && old && profileSetMemberIds(rid,slot).contains(oldId) && old.availableForTarget()) {
        publishSelection(rid,old)
        return
    }
    finishProfile(old)
    raw.cancelModeTimeout()
    if (policy=='wait') {
        waitForProfileSetFunction(rid,"${profileSetLabel(rid,slot)} selected; select a function.")
        return
    }
    def target=defaultForProfileSet(rid,slot)
    if (!target) {
        waitForProfileSetFunction(rid,"${profileSetLabel(rid,slot)} selected; no compatible default. Select a function.")
        return
    }
    // A selection synchronizes the value without commanding the physical device.
    publishSelection(rid,target)
    raw.reportFunctionSelection("Selected ${target.profileName()} (profile set ${profileSetLabel(rid,slot)})")
    target.onSelected()
    armTimeout(rid)
}
void configureProfileSetSelection(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    String current=raw.currentValue('activeProfileSetId')?.toString()
    String linked=targetProfileSet(rid,selectedTarget(rid))
    Map remembered=state.profileSetBindings ?: [:]
    String signature="${selectedTarget(rid)}:${linked ?: ''}".toString()
    boolean bindingChanged=remembered[rid]!=signature
    remembered[rid]=signature; state.profileSetBindings=remembered
    Map enabled=state.profileSetEnabled ?: [:]
    boolean newlyEnabled=profileSetSlots(rid) && enabled[rid]!=true
    enabled[rid]=!profileSetSlots(rid).isEmpty(); state.profileSetEnabled=enabled
    if (!profileSetOptions(rid).containsKey(current) || newlyEnabled || (linked && bindingChanged)) {
        String next=linked ?: defaultProfileSet(rid)
        if (!current && next=='__global__') publishProfileSet(rid,next)
        else activateProfileSet(rid,next)
    } else publishProfileSet(rid,current)
}
String resolveProfileSet(String rid,String identifier) {
    Map opts=profileSetOptions(rid)
    if (opts.containsKey(identifier)) return identifier
    List found=opts.findAll { id,name -> name.equalsIgnoreCase(identifier ?: '') }.keySet().toList()
    found.size()==1 ? found[0].toString() : null
}
void selectProfileSetFromRaw(String dni,String identifier) {
    String rid=dialIdFromDni(dni); if (!rid || settings.enabled==false) return
    String slot=resolveProfileSet(rid,identifier)
    if (slot) activateProfileSet(rid,slot)
    else log.warn 'HTDC: unknown or ambiguous profile set'
}

void selectTarget(String rid,String identifier,String overrideProfileSet=null) {
    Map opts=targetOptions(rid)
    String slot=opts.containsKey(identifier) ? identifier : null
    if (!slot) {
        List matches=opts.findAll { id,name -> name.equalsIgnoreCase(identifier ?: '') }.keySet().toList()
        if (matches.size()==1) slot=matches[0].toString()
    }
    if (!slot) { log.warn 'HTDC: unknown or ambiguous shared target'; return }
    List dynamicProfiles=profilesFor(rid).findAll { it.usesSharedTarget() }
    if (selectedTarget(rid)!=slot) {
        // Deliver any final value to the OLD target before changing the selection.
        dynamicProfiles.each { finishProfile(it) }
        publishTarget(rid,slot)
        dynamicProfiles.each { it.sharedTargetChanged() }
    } else { publishTarget(rid,slot); dynamicProfiles.each { it.sharedTargetChanged() } }
    String linked=targetProfileSet(rid,slot)
    Map remembered=state.profileSetBindings ?: [:]
    remembered[rid]="${slot}:${linked ?: ''}".toString(); state.profileSetBindings=remembered
    String next=overrideProfileSet ?: linked
    if (next) activateProfileSet(rid,next)
    else refreshActive(rid)
}
void selectTargetFromRaw(String dni,String identifier) {
    String rid=dialIdFromDni(dni); if (rid && settings.enabled!=false) selectTarget(rid,identifier)
}
void configureTargetSubscriptions() {
    unsubscribe('dynamicTargetEvent')
    List devices=(state.dials ?: [:]).keySet().collectMany { rid -> targetSlots(rid.toString()).collectMany { slot -> slotDevices(rid.toString(),slot) } }.unique { it.id.toString() }
    devices.each { t ->
        try { subscribe(t,'dynamicTargetEvent') }
        catch (Exception ex) { log.warn "HTDC: could not subscribe to ${t.displayName}; synchronization on selection and rotation remains available." }
    }
}
void dynamicTargetEvent(evt) {
    if (settings.enabled==false) return
    String id=evt.deviceId?.toString(); if (!id) return
    (state.dials ?: [:]).keySet().each { rid ->
        if (selectedTargetDevices(rid.toString()).any { it.id.toString()==id }) {
            profilesFor(rid.toString()).findAll { it.usesSharedTarget() }.each { it.sharedReferenceEvent(id,evt.name?.toString()) }
        }
    }
}
void finishProfile(pr) {
    if (pr) {
        try { pr.finishRotation() } catch (Exception ex) { log.warn "HTDC could not finish previous function: ${ex.message}" }
    }
}
void selectProfile(String rid, String identifier) {
    def raw = rawDevice(rid); if (!raw) return
    List p = profilesFor(rid)
    def selected = p.find { it.id.toString() == identifier }
    if (!selected) {
        List matches = p.findAll { it.profileName().equalsIgnoreCase(identifier ?: '') }
        if (matches.size() == 1) selected = matches[0]
    }
    if (!selected) { log.warn "HTDC: unknown or ambiguous profile for dial ${rid}"; return }
    if (!selected.availableForTarget()) {
        String reason="${selected.profileName()} is unavailable for selected target."
        raw.reportFunctionSelection(reason)
        log.warn "HTDC: ${reason}"
        // Rejected selection does not displace a still-compatible mode or unlock.
        return
    }
    def old = activeProfile(rid)
    if (old && old.id != selected.id) finishProfile(old)
    publishSelection(rid, selected)
    raw.reportFunctionSelection("Selected ${selected.profileName()}")
    selected.onSelected()
    armTimeout(rid)
}
void armTimeout(String rid) {
    def raw = rawDevice(rid); if (!raw) return
    if (idleAction(rid) == 'keep') raw.cancelModeTimeout()
    else raw.armModeTimeout(idleSeconds(rid))
}
void lockDial(String rid) {
    def raw = rawDevice(rid); if (!raw) return
    finishProfile(activeProfile(rid))
    raw.cancelModeTimeout()
    publishSelection(rid, null, true)
    raw.markIdle()
}
void revertDial(String rid) {
    def raw = rawDevice(rid); if (!raw) return
    def old = activeProfile(rid); def target = defaultProfileFor(rid)
    finishProfile(old)
    raw.cancelModeTimeout()
    if (!target && profilesFor(rid)) {
        blockIncompatible(rid,'Default function unavailable for selected target. Select a compatible function.')
        return
    }
    publishSelection(rid, target)
    if (target) raw.reportFunctionSelection("Returned to default: ${target.profileName()}")
    target?.onSelected()
}
void modeTimeoutFromRaw(String dni) {
    String rid = dialIdFromDni(dni); if (!rid) return
    if (idleAction(rid) == 'lock') lockDial(rid)
    else if (idleAction(rid) == 'revert') revertDial(rid)
}
void selectFromRaw(String dni, String identifier) { String rid = dialIdFromDni(dni); if (rid) selectProfile(rid, identifier) }
void buttonGestureFromRaw(String dni, Integer number, String gesture) {
    String rid = dialIdFromDni(dni); if (!rid || settings.enabled == false) return
    List targets=targetSlots(rid).findAll { targetButton(rid,it)==number && targetGesture(rid,it)==gesture && slotDevices(rid,it) }
    if (targets.size()>1) log.warn 'HTDC: duplicate target gesture; lowest target number wins.'
    List sets=profileSetSlots(rid).findAll { profileSetButton(rid,it)==number && profileSetGesture(rid,it)==gesture }
    if (sets.size()>1) log.warn 'HTDC: duplicate profile set selection gesture; lowest set number wins.'
    String desired=sets ? sets[0].toString() : null
    if (targets) selectTarget(rid,targets[0].toString(),desired)
    else if (desired) activateProfileSet(rid,desired)
    // An explicit mapping reserves the gesture, even if its profile is
    // paused, deleted or incompatible. Never silently trigger a global action.
    List assigned=profileSetMappings(rid,selectedProfileSet(rid)).findAll { it.button==number && it.gesture==gesture }
    if (assigned) {
        if (assigned.size()>1) log.warn 'HTDC: duplicate profile set mapping; first mapping wins.'
        String id=assigned[0].profile
        def mapped=profilesFor(rid).find { it.id.toString()==id }
        if (mapped) selectProfile(rid,id)
        else rawDevice(rid)?.reportFunctionSelection("Profile set mapping unavailable: #${id}")
        return
    }
    List candidates = profilesFor(rid).findAll { it.selectionButton() == number && it.selectionGesture() == gesture }
    List available = candidates.findAll { it.availableForTarget() }
    if (available.size() > 1) log.warn 'HTDC: duplicate compatible gesture mapping; lowest profile ID wins.'
    // A button can be reused for functions appropriate to different target sets.
    // If none is compatible, use the common rejection path for diagnostics.
    if (available) selectProfile(rid, available[0].id.toString())
    else if (candidates) selectProfile(rid, candidates[0].id.toString())
}
void handleHueResource(Map r) {
    if (settings.enabled == false) return
    String rid = r.id?.toString(); if (!rid) return
    if (r.type == 'relative_rotary' && (state.dials ?: [:]).containsKey(rid)) {
        Map report = (r.relative_rotary?.rotary_report ?: r.relative_rotary?.last_event) as Map
        if (!report || !(report.action in ['start','repeat'])) return
        Map rot = report.rotation as Map
        if (!rot || !(rot.direction in ['clock_wise','counter_clock_wise'])) return
        if (!(rot.steps instanceof Number) || rot.steps <= 0) return
        int steps = rot.steps as Integer; int duration = Math.max(0, (rot.duration ?: 0) as Integer)
        int delta = rot.direction == 'clock_wise' ? steps : -steps
        if (settings.debugLogging) log.debug "HTDC ${state.dials[rid].name}: ${report.action} ${rot.direction}, ${steps} steps, ${duration} ms"
        def raw = rawDevice(rid); if (!raw) return
        // A short press followed immediately by rotation is unambiguously a single tap.
        raw.checkModeTimeout()
        raw.commitPendingTaps()
        // Recheck compatibility at input time as well as on selection, so a
        // changed device driver or edited target cannot leave an invalid mode active.
        String stored=raw.currentValue('activeProfileId')?.toString()
        def configured=profilesFor(rid).find { it.id.toString()==stored }
        if (configured && !configured.availableForTarget()) refreshActive(rid)
        if (dialLocked(rid) || dialWaiting(rid) || dialIncompatible(rid) || (idleAction(rid) == 'lock' && !activeProfile(rid))) {
            raw.reportIgnoredRotation(delta)
            return
        }
        def active = activeProfile(rid)
        if (!active && profilesFor(rid)) {
            blockIncompatible(rid,'No compatible default function. Select a compatible function.')
            raw.reportIgnoredRotation(delta)
            return
        }
        if (active) armTimeout(rid)
        raw.reportRotation(delta, duration, report.action.toString())
        if (active) active.rotate(delta, duration, report.action.toString())
    } else if (r.type == 'button') {
        Map b = (state.buttons ?: [:])[rid]; if (!b) return
        String event = (r.button?.button_report?.event ?: r.button?.last_event)?.toString()
        if (!event) return
        if (settings.debugLogging) log.debug "HTDC button ${b.number}: ${event}"
        rawDevice(b.dial.toString())?.reportButton(b.number as Integer, event)
    }
}
