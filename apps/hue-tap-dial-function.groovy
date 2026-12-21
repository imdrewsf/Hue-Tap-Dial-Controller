/*
 * Hue Tap Dial Function
 * Hue Tap Dial Controller v0.3.16 beta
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

definition(name:'Hue Tap Dial Function', namespace:'imdrewsf', author:'Andrew Peck',
    description:'Map one rotary input to a virtual value or physical targets.', parent:'imdrewsf:Hue Tap Dial Controller', category:'Convenience')
preferences { page(name:'mainPage') }
Map types() { [brightness:'Dimmer (brightness)',volume:'Volume',hue:'Color wheel (hue)',saturation:'Saturation',ct:'Color temperature',blinds:'Blinds / shade position',fan:'Fan speed',heat:'Heating setpoint',cool:'Cooling setpoint',scene:'Scene selection',generic:'Generic numeric value',universal:'Universal device control',relative:'Raw relative rotation'] }
Map spec() {
    switch(settings.mode) {
        case 'universal': return universalSpec()
        case 'brightness': return [driver:'Dimmer',attr:'level',cap:'switchLevel',min:0,max:100,step:1,scale:0.5]
        case 'volume': return [driver:'Volume',attr:'volume',cap:'audioVolume',min:0,max:100,step:1,scale:0.5]
        case 'hue': return [driver:'Color',attr:'hue',cap:'colorControl',min:0,max:100,step:1,scale:0.5]
        case 'saturation': return [driver:'Color',attr:'saturation',cap:'colorControl',min:0,max:100,step:1,scale:0.5]
        case 'ct': return [driver:'Color Temperature',attr:'colorTemperature',cap:'colorTemperature',min:2200,max:6500,step:50,scale:20]
        case 'blinds': return [driver:'Shade',attr:blindProperty(),cap:blindProperty()=='tilt' && settings.tiltPicker!='shade' ? 'windowBlind' : 'windowShade',min:0,max:100,step:1,scale:0.5]
        case 'fan': return [driver:'Fan',attr:'speed',cap:'fanControl',min:0,max:fanSpeeds().size()-1,step:1,scale:0.1]
        case 'heat': return [driver:'Heating',attr:'heatingSetpoint',cap:'thermostatHeatingSetpoint',min:location.temperatureScale=='C'?15:60,max:location.temperatureScale=='C'?27:80,step:location.temperatureScale=='C'?0.5:1,scale:0.1]
        case 'cool': return [driver:'Cooling',attr:'coolingSetpoint',cap:'thermostatCoolingSetpoint',min:location.temperatureScale=='C'?18:65,max:location.temperatureScale=='C'?30:85,step:location.temperatureScale=='C'?0.5:1,scale:0.1]
        case 'scene': return [driver:'Numeric',attr:'value',cap:'switch',min:1,max:Math.max(1,(settings.sceneCount ?: 3) as Integer),step:1,scale:0.1]
        case 'relative': return [driver:'Numeric',attr:'value',min:-100000,max:100000,step:1,scale:1]
        default: return [driver:'Numeric',attr:'value',min:0,max:100,step:1,scale:0.5]
    }
}
String blindProperty() { settings.blindProperty == 'tilt' ? 'tilt' : 'position' }
String blindCommand(t) {
    if (blindProperty() == 'position') return t.hasCommand('setPosition') ? 'setPosition' : null
    if (t.hasCommand('setTiltLevel')) return 'setTiltLevel'
    if (t.hasCommand('setTilt')) return 'setTilt'
    return null
}
// Universal mode deliberately uses the existing HTDC Numeric endpoint. Only
// commands which accept a single rotary value are offered (no arbitrary code).
Map universalKnown() {
    [setLevel:[attr:'level',label:'Brightness',min:0,max:100,step:1,scale:0.5],
     setVolume:[attr:'volume',label:'Volume',min:0,max:100,step:1,scale:0.5],
     setHue:[attr:'hue',label:'Hue',min:0,max:100,step:1,scale:0.5],
     setSaturation:[attr:'saturation',label:'Saturation',min:0,max:100,step:1,scale:0.5],
     setColorTemperature:[attr:'colorTemperature',label:'Color temperature',min:2200,max:6500,step:50,scale:20],
     setPosition:[attr:'position',label:'Position',min:0,max:100,step:1,scale:0.5],
     setTiltLevel:[attr:'tilt',label:'Tilt',min:0,max:100,step:1,scale:0.5],
     setTilt:[attr:'tilt',label:'Tilt',min:0,max:100,step:1,scale:0.5],
     setHeatingSetpoint:[attr:'heatingSetpoint',label:'Heating setpoint',min:location.temperatureScale=='C'?15:60,max:location.temperatureScale=='C'?27:80,step:location.temperatureScale=='C'?0.5:1,scale:0.1],
     setCoolingSetpoint:[attr:'coolingSetpoint',label:'Cooling setpoint',min:location.temperatureScale=='C'?18:65,max:location.temperatureScale=='C'?30:85,step:location.temperatureScale=='C'?0.5:1,scale:0.1],
     setSpeed:[attr:'speed',label:'Fan speed'],setThermostatMode:[attr:'thermostatMode',label:'Thermostat mode'],
     setThermostatFanMode:[attr:'thermostatFanMode',label:'Thermostat fan mode']]
}
// Retain the legacy field chosen by existing installations, while showing
// the same all-device picker for either field. New profiles use universalActuator.
String universalTargetSettingKey() {
    if (settings.universalPicker=='sensor' && state.legacyUniversalSensor!=true) state.legacyUniversalSensor=true
    state.legacyUniversalSensor==true ? 'universalSensor' : 'universalActuator'
}
def universalTarget() {
    def t=settings[universalTargetSettingKey()]
    if (!t || t.deviceNetworkId?.startsWith('htdc-')) return null
    t
}
Map universalCommands() { universalCommandsFor(universalTarget()) }
Map universalCommandsFor(t) {
    Map result=[:]; if (!t) return result
    Map known=universalKnown()
    List commands=[]
    try { commands=t.supportedCommands ?: [] } catch (Exception ignored) { return result }
    commands.each { c ->
        String name=c.name?.toString()
        if (name && t.hasCommand(name)) {
            def params=null
            try { params=c.parameters } catch (Exception ignored) {}
            Map k=known[name] ?: [:]
            // Hubitat reports parameter maps for newer drivers, and some older
            // drivers report bare type strings. Never infer multiple required args.
            if (params instanceof List && params.size()>0) {
                def p=params[0]
                String type=(p instanceof Map ? p.type : p)?.toString()?.toUpperCase()
                boolean optionalTail=params.size()==1 ||
                    (name in ['setLevel','setColorTemperature'] && params.size()<=(name=='setLevel'?2:3)) ||
                    (params.size()>1 && params.drop(1).every { a -> a instanceof Map && (a.required==false || a.optional==true) })
                if (optionalTail && type in ['NUMBER','DECIMAL','INTEGER','DOUBLE','FLOAT','LONG','BIGDECIMAL']) {
                    result[name]=[kind:'number',label:k.label ?: name,attr:k.attr]
                } else if (params.size()==1 && type in ['ENUM','STRING'] && p instanceof Map) {
                    def vals=p.constraints ?: p.values
                    if (vals instanceof Collection && vals.size()>0) result[name]=[kind:'enum',label:k.label ?: name,attr:k.attr,values:vals.collect { it.toString() }.unique()]
                }
            } else if (params==null || (params instanceof List && params.isEmpty())) {
                // Known numeric setters are usable even when older firmware omits
                // parameter metadata. Unknown setters require explicit opt-in.
                if (k.min!=null) result[name]=[kind:'number',label:k.label,attr:k.attr,unverified:true]
                else if (settings.universalUntyped==true && name.startsWith('set') && name.size()>3) result[name]=[kind:'number',label:name,unverified:true]
            }
        }
    }
    result
}
Map universalChoice() { universalCommands()[settings.universalCommand?.toString()] ?: [:] }
boolean universalEnum() { universalChoice().kind=='enum' }
List universalValues() { universalChoice().values ?: [] }
List universalAttributes() {
    def t=universalTarget(); if (!t) return []
    try { return (t.supportedAttributes ?: []).collect { it.name?.toString() }.findAll { it }.unique().sort() }
    catch (Exception ignored) { return [] }
}
String universalSyncAttribute() {
    if (settings.universalSync==false) return null
    String chosen=settings.universalAttribute?.toString() ?: '__auto__'
    if (chosen=='__none__') return null
    List attrs=universalAttributes()
    if (chosen!='__auto__') return attrs.contains(chosen) ? chosen : null
    String cmd=settings.universalCommand?.toString(); if (!cmd) return null
    List guesses=[]
    if (universalChoice().attr) guesses << universalChoice().attr
    if (cmd.startsWith('set') && cmd.size()>3) {
        String suffix=cmd.substring(3)
        guesses << suffix.substring(0,1).toLowerCase()+suffix.substring(1)
    }
    if (cmd=='setTiltLevel' || cmd=='setTilt') guesses.addAll(['tilt','tiltLevel'])
    guesses.find { attrs.contains(it) }?.toString()
}
Map universalSpec() {
    Map k=universalKnown()[settings.universalCommand?.toString()] ?: [:]
    if (universalEnum()) return [driver:'Numeric',attr:universalSyncAttribute(),cap:'actuator',min:0,max:Math.max(0,universalValues().size()-1),step:1,scale:0.1]
    [driver:'Numeric',attr:universalSyncAttribute(),cap:'actuator',min:k.min!=null?k.min:0,max:k.max!=null?k.max:100,step:k.step ?: 1,scale:k.scale ?: 0.5]
}
String universalConfirmKey() { "universalConfirm_${universalTarget()?.id}_${settings.universalCommand}" }
boolean universalReady() {
    def t=universalTarget(); Map c=universalChoice()
    if (!t || !c.kind || !t.hasCommand(settings.universalCommand?.toString())) return false
    if (settings.universalSync!=false && settings.universalAttribute && !(settings.universalAttribute in ['__auto__','__none__']) && !universalSyncAttribute()) return false
    if (c.unverified && settings[universalConfirmKey()]!=true) return false
    true
}
void universalOutput(t, BigDecimal v) {
    String cmd=settings.universalCommand?.toString(); Map choice=universalChoice()
    if (!universalReady() || !t || !t.hasCommand(cmd) || (usesSharedTarget() && !sharedCompatible(t))) return
    if (choice.kind=='enum') {
        List vals=choice.values ?: []; int index=v.intValue()
        if (index>=0 && index<vals.size()) t."${cmd}"(vals[index].toString())
    } else {
        // Choose Integer for whole numbers, BigDecimal for fractions; preserve
        // numeric types instead of sending text to custom driver commands.
        if (v.remainder(1G)==0 && v>=-2147483648G && v<=2147483647G) t."${cmd}"(v.intValue())
        else t."${cmd}"(v)
    }
}
List fanSpeeds() { List all=['off','low','medium-low','medium','medium-high','high','auto']; List selected=(settings.fanOptions ?: ['off','low','medium','high']) as List; all.findAll { selected.contains(it) } ?: ['off','low','medium','high'] }
String getDialId() { settings.dial?.toString() }
String profileName() { app.label ?: settings.profileLabel ?: types()[settings.mode] ?: 'Function' }
String functionTypeLabel() { types()[settings.mode] ?: 'Not configured' }
String selectionGestureLabel() { [initial:'Immediate press',push:'Single push',held:'Long press',double:'Double tap',released:'Release'][selectionGesture()] ?: selectionGesture() }
boolean canDuplicate() { state.createdMode != null && settings.dial && settings.mode && settings.profileLabel ? true : false }
// Copy preferences, not live values, app/device identities, pending output or timers.
// Typed device settings use IDs; Hubitat may require the new child to select them manually.
Map duplicateConfiguration() {
    Map schema = [dial:'enum',mode:'enum',delivery:'enum',targetSource:'enum',fanOptions:'enum',universalPicker:'enum',
        universalUntyped:'bool',universalCommand:'enum',universalSync:'bool',universalAttribute:'enum',
        sceneCount:'number',blindProperty:'enum',tiltPicker:'enum',forceSaturation:'bool',hueSaturation:'number',
        syncTarget:'bool',referenceId:'enum',minValue:'decimal',maxValue:'decimal',increment:'decimal',
        sensitivity:'decimal',acceleration:'bool',fastThreshold:'decimal',fastMultiplier:'decimal',wrap:'bool',
        reverse:'bool',timing:'enum',intervalMs:'number',idleMs:'number']
    Map result = [:]
    schema.each { key, type ->
        def value = settings[key]
        if (key == 'delivery' && value == 'combined') value = 'direct'
        if (value != null) result[key] = [type:type, value:value instanceof Collection ? value.collect { it.toString() } : value]
    }
    result.delivery=[type:'enum',value:direct()?'direct':'virtual']
    result.targetSource=[type:'enum',value:usesSharedTarget()?'shared':'fixed']
    if (settings.mode == 'universal') {
        String key = universalTargetSettingKey()
        if (key=='universalSensor') result.universalPicker=[type:'enum',value:'sensor']
        def target = universalTarget()
        if (target) result[key] = [type:'capability.*', value:target.id.toString()]
        // Untyped command confirmations are intentionally not carried over.
    } else if (settings.mode == 'scene' && direct()) {
        (1..Math.max(1,Math.min(20,(settings.sceneCount ?: 3) as Integer))).each { i ->
            def target = settings["scene${i}"]
            if (target) result["scene${i}".toString()] = [type:'capability.switch',value:target.id.toString()]
        }
    } else if (direct() && spec().cap && !usesSharedTarget()) {
        List ids = targetsList().collect { it.id.toString() }
        if (ids) result.targets = [type:"capability.${spec().cap}".toString(),value:ids]
    }
    result
}
String importDuplicate(Map config, String name) {
    // Called on a newly created child only. Never initialize or issue commands here.
    if (state.createdMode || virtualDevice()) return 'Copy refused: destination already initialized.'
    state.configured = false
    state.copyReview = true
    app.updateSetting('paused',[type:'bool',value:true])
    app.updateSetting('buttonNumber',[type:'enum',value:'0'])
    app.updateSetting('buttonGesture',[type:'enum',value:'initial'])
    app.updateSetting('defaultProfile',[type:'bool',value:false])
    app.updateSetting('profileLabel',[type:'text',value:name])
    app.updateLabel(name)
    List failed = []
    config.each { key, entry ->
        try {
            // Copies of older profiles use the canonical output setting too.
            def preference = key == 'delivery' && entry.value == 'combined' ? [type:'enum',value:'direct'] : entry
            app.updateSetting(key.toString(),preference)
        }
        catch (Exception ex) { failed << key.toString() }
    }
    state.copyFailed = failed
    state.copyExpectedTargets = config.findAll { key, entry -> entry.type.toString().startsWith('capability.') }.keySet().collect { it.toString() }
    state.copyReview = true
    failed ? "Some settings could not be copied: ${failed.join(', ')}. Reselect them.".toString() : 'Settings copied; verify the target device selections.'
}
String profileKind() {
    if (state.profileKind in ['fixed','dynamic','virtual']) return state.profileKind.toString()
    if (!settings.mode && !settings.delivery && !settings.targetSource) return 'virtual'
    usesSharedTarget() ? 'dynamic' : direct() ? 'fixed' : 'virtual'
}
String profileKindLabel() { [fixed:'Fixed device profile',dynamic:'Dynamic device profile',virtual:'Virtual profile'][profileKind()] }
String profileStateLabel() { settings.paused==true ? 'Paused' : state.configured==true ? 'Ready' : 'Needs setup' }
Map functionOptionsFor(String kind) {
    Map choices=types()
    if (kind=='fixed') choices=choices.findAll { k,v -> !(k in ['generic','relative']) }
    else if (kind=='dynamic') choices=choices.findAll { k,v -> !(k in ['scene','generic','relative']) }
    else if (kind=='virtual') choices=choices.findAll { k,v -> k!='universal' }
    choices
}
void prepareNewProfile(String rid,String kind,String name) {
    if (state.createdMode || virtualDevice() || !(kind in ['fixed','dynamic','virtual']) || !parent.dialOptions().containsKey(rid)) throw new IllegalStateException('Cannot prepare this profile')
    state.profileKind=kind
    state.configured=false
    app.updateSetting('dial',[type:'enum',value:rid])
    app.updateSetting('profileLabel',[type:'text',value:name])
    app.updateSetting('paused',[type:'bool',value:false])
    app.updateSetting('delivery',[type:'enum',value:kind=='virtual'?'virtual':'direct'])
    app.updateSetting('targetSource',[type:'enum',value:kind=='dynamic'?'shared':'fixed'])
    app.updateLabel(name)
}
// Drafts from earlier versions can choose a category once. Existing configured
// profiles retain the exact original delivery and target-source settings.
void applyDraftKind() {
    if (state.createdMode || state.profileKind || !(settings.draftKind in ['fixed','dynamic','virtual'])) return
    String kind=settings.draftKind.toString()
    state.profileKind=kind
    app.updateSetting('delivery',[type:'enum',value:kind=='virtual'?'virtual':'direct'])
    app.updateSetting('targetSource',[type:'enum',value:kind=='dynamic'?'shared':'fixed'])
}
boolean profileEnabled() { settings.paused != true && state.configured == true }
boolean isDefaultProfile() { settings.defaultProfile == true }
Integer selectionButton() { (settings.buttonNumber ?: '0') as Integer }
String selectionGesture() { settings.buttonGesture?.toString() ?: 'initial' }
String dni() { "htdc-profile-${app.id}" }
def virtualDevice() { getChildDevice(dni()) }
// The old combined setting had exactly the same behavior as direct.
// Keep the alias at runtime until a previously installed profile is opened or saved.
boolean direct() {
    if (state.profileKind=='virtual') return false
    if (state.profileKind in ['fixed','dynamic']) return spec().cap!=null
    settings.mode=='universal' || (settings.delivery in ['direct','combined'] && spec().cap != null)
}
void migrateDelivery() {
    if (settings.delivery == 'combined') {
        try { app.updateSetting('delivery',[type:'enum',value:'direct']) }
        catch (Exception ex) { log.warn "Unable to migrate legacy output preference: ${ex.message}" }
    }
}
boolean supportsSharedTarget() { settings.mode && !(settings.mode in ['scene','relative','generic']) && spec().cap != null }
boolean usesSharedTarget() { (state.profileKind ? state.profileKind=='dynamic' : settings.targetSource=='shared') && direct() && supportsSharedTarget() }
boolean sharedCompatible(t) {
    if (!t || t.deviceNetworkId?.startsWith('htdc-')) return false
    if (settings.mode=='universal') {
        Map template=universalChoice(); Map candidate=universalCommandsFor(t)[settings.universalCommand?.toString()] ?: [:]
        if (!universalReady() || !template.kind || candidate.kind!=template.kind) return false
        if (candidate.unverified && t.id.toString()!=universalTarget()?.id?.toString()) return false
        return template.kind!='enum' || candidate.values==template.values
    }
    switch(settings.mode) {
        case 'brightness': return t.hasCommand('setLevel') && t.hasCommand('off')
        case 'volume': return t.hasCommand('setVolume')
        case 'hue': return t.hasCommand(settings.forceSaturation ? 'setColor' : 'setHue')
        case 'saturation': return t.hasCommand('setSaturation')
        case 'ct': return t.hasCommand('setColorTemperature')
        case 'blinds': return blindCommand(t)!=null
        case 'fan': return t.hasCommand('setSpeed')
        case 'heat': return t.hasCommand('setHeatingSetpoint')
        case 'cool': return t.hasCommand('setCoolingSetpoint')
    }
    false
}
List sharedCandidates() { (parent.selectedTargetDevices(getDialId()) ?: []).findAll { sharedCompatible(it) } }
// Availability is separate from enabled/configured status. Incompatible shared
// profiles stay installed and retain their mappings; only activation is gated.
boolean availableForTarget() { !usesSharedTarget() || !sharedCandidates().isEmpty() }
String sharedKey() { parent.selectedTargetKey(getDialId()) ?: '' }
List targetsList() {
    if (!direct() || settings.mode == 'scene') return []
    if (usesSharedTarget()) return sharedCandidates()
    if (settings.mode=='universal') { def t=universalTarget(); return t ? [t] : [] }
    return (settings.targets ?: []).findAll { !it.deviceNetworkId?.startsWith('htdc-') }
}
def mainPage() {
    migrateDelivery()
    applyDraftKind()
    Map s=spec()
    String kind=profileKind()
    boolean orphanDraft=!state.createdMode && !state.profileKind && !state.copyReview
    dynamicPage(name:'mainPage',title:"${profileKindLabel()} · 0.3.16 beta",install:true,uninstall:true) {
        section('Function profile') {
            if (state.copyReview) {
                paragraph 'Duplicated profile: check its devices and settings, then turn off Pause and select Done. Configure its button assignments separately in the controller.'
                if (state.copyFailed) paragraph "Settings requiring review: ${state.copyFailed.join(', ')}"
                List missing=(state.copyExpectedTargets ?: []).findAll { !settings[it] }
                if (missing) paragraph "Reselect target devices: ${missing.join(', ')}"
            }
            input 'profileLabel','text',title:'Profile name',required:true,submitOnChange:true
            if (settings.dial) paragraph "Tap Dial: ${parent.dialOptions()[settings.dial] ?: settings.dial}"
            else input 'dial','enum',title:'Tap Dial',options:parent.dialOptions(),required:true,submitOnChange:true
            if (orphanDraft) {
                input 'draftKind','enum',title:'Profile type',options:[fixed:'Fixed device profile',dynamic:'Dynamic device profile',virtual:'Virtual profile'],defaultValue:kind,required:true,submitOnChange:true
                paragraph 'Choose the type of this unfinished profile.'
            } else {
                paragraph "Profile type: ${profileKindLabel()}"
                if (state.createdMode) paragraph "Function: ${types()[settings.mode]}. Create another profile to use a different function or type."
                else input 'mode','enum',title:'Function type',options:functionOptionsFor(kind),required:true,submitOnChange:true
            }
            input 'paused','bool',title:'Pause this profile',defaultValue:false
        }
        if (settings.mode && !orphanDraft) {
            section(kind=='fixed'?'Devices to control':kind=='dynamic'?'Dynamic device profile settings':'Virtual output settings') {
                if (kind=='dynamic') paragraph 'The dial adjusts compatible devices in the selected device set. Choose the function settings here; choose devices separately under Dial-controlled device sets in the controller.'
                else if (kind=='virtual') paragraph 'This profile reports a value through its virtual device. It does not control physical devices directly.'
                else paragraph 'This profile always controls its assigned device or group, regardless of which device set is selected.'
                if (settings.mode == 'fan') input 'fanOptions','enum',title:'Supported speeds (fixed order)',options:['off','low','medium-low','medium','medium-high','high','auto'],multiple:true,defaultValue:['off','low','medium','high'],submitOnChange:true
                if (settings.mode=='universal') {
                    input universalTargetSettingKey(),'capability.*',title:usesSharedTarget()?'Example device (choose a compatible command)':'Device to control',multiple:false,required:true,submitOnChange:true,showFilter:true
                    if (universalTarget()) {
                        input 'universalUntyped','bool',title:'Show custom setters with missing parameter metadata (advanced)',defaultValue:false,submitOnChange:true
                        Map choices=universalCommands()
                        Map options=choices.collectEntries { name,c -> [(name.toString()):"${c.label} — ${name}(${c.kind=='enum'?'choice':'number'})${c.unverified?' [verify signature]':''}"] }
                        if (options) input 'universalCommand','enum',title:'Property to control / device command',options:options,required:true,submitOnChange:true
                        else paragraph 'No compatible single-value commands were found on this device.'
                        Map choice=universalChoice()
                        if (choice.kind) {
                            if (choice.unverified) input universalConfirmKey(),'bool',title:'I verified that the selected command accepts one numeric argument',defaultValue:false,required:true,submitOnChange:true
                            if (choice.kind=='enum') paragraph "Dial positions (0-based): ${choice.values.join(' → ')}. Order is defined by the device driver."
                            input 'universalSync','bool',title:'Synchronize with the device’s current value',defaultValue:true,submitOnChange:true
                            if (settings.universalSync!=false) {
                                Map attrs=['__auto__':'Automatic (match command to attribute)','__none__':'No synchronization attribute']
                                universalAttributes().each { a -> attrs[a]=a }
                                input 'universalAttribute','enum',title:'Synchronization attribute',options:attrs,defaultValue:'__auto__',required:true,submitOnChange:true
                                if (usesSharedTarget()) paragraph 'The selected set’s preferred reference is used if it supports the command and selected synchronization attribute. Otherwise a compatible device in the set is used.'
                                String attr=universalSyncAttribute()
                                if (attr) paragraph "Reading ${attr}: ${universalTarget().currentValue(attr)}. The attribute must report a number or matching choice."
                                else paragraph 'No matching attribute; the virtual endpoint will maintain its own value. Select an attribute manually if available.'
                            }
                            paragraph "Output: ${settings.universalCommand}(${choice.kind=='enum'?'selected choice':'dial value'}). Confirm the safe value range for this device before rotating."
                        }
                    } else paragraph 'Select a physical or independently installed virtual target. HTDC-generated targets are excluded to prevent loops.'
                } else if (settings.mode == 'scene') {
                    input 'sceneCount','number',title:'Number of scene slots (1–20)',range:'1..20',defaultValue:3,required:true,submitOnChange:true
                    if (direct()) (1..Math.max(1,Math.min(20,(settings.sceneCount ?: 3) as Integer))).each { i -> input "scene${i}",'capability.switch',title:"Slot ${i}: scene switch",required:true,multiple:false }
                } else if (direct()) {
                    if (settings.mode == 'blinds') {
                        input 'blindProperty','enum',title:'Property to control',options:[position:'Position (raise/lower)',tilt:'Tilt (slat angle)'],defaultValue:'position',required:true,submitOnChange:true
                        if (!usesSharedTarget() && blindProperty()=='tilt') input 'tiltPicker','enum',title:'Target device capability',options:[blind:'Window Blind (standard)',shade:'Window Shade (custom tilt drivers)'],defaultValue:'blind',required:true,submitOnChange:true
                        paragraph 'The virtual shade position represents the selected property. Synchronization reads that property from the physical device.'
                    }
                    if (!usesSharedTarget()) input 'targets',"capability.${s.cap}",title:'Devices to control',multiple:true,required:true,submitOnChange:true
                    if (settings.mode=='blinds') targetsList().each { t ->
                        String cmd=blindCommand(t)
                        if (!cmd) paragraph "Warning: ${t.displayName} has no supported ${blindProperty()} command. This target will be skipped."
                        else if (!t.hasAttribute(blindProperty())) paragraph "Warning: ${t.displayName} supports ${cmd} but does not report ${blindProperty()}; reference synchronization is unavailable for this target."
                        else paragraph "${t.displayName}: ${cmd}() / ${blindProperty()}"
                    }
                    if (settings.mode == 'hue') {
                        input 'forceSaturation','bool',title:'Set saturation with every hue change',defaultValue:false,submitOnChange:true
                        if (settings.forceSaturation) input 'hueSaturation','number',title:'Color saturation (%)',range:'1..100',defaultValue:100,required:true
                    }
                    if (settings.mode in ['heat','cool']) paragraph "Use the hub's temperature scale (${location.temperatureScale}); adjust range accordingly."
                    input 'syncTarget','bool',title:'Start adjustments from the device’s current value',defaultValue:true,submitOnChange:true
                    if (usesSharedTarget() && settings.syncTarget != false) paragraph 'Uses the selected device set’s reference when it can report this function. Otherwise, uses the first compatible device that reports the value.'
                    if (!usesSharedTarget() && settings.syncTarget != false && settings.targets) input 'referenceId','enum',title:'Reference device (defaults to first selected target)',options:targetsList().collectEntries { [(it.id.toString()):it.displayName] },required:false
                    paragraph 'Companion-created devices are excluded as direct targets to prevent loops.'
                }
            }
            if (settings.mode!='universal' || universalChoice().kind) section('Rotation behavior') {
                if (settings.mode != 'relative') {
                    if (!(settings.mode in ['scene','fan']) && !(settings.mode=='universal' && universalEnum())) {
                        if (settings.mode=='universal') paragraph 'Confirm the minimum, maximum and increment in the target command’s native units, especially after changing the target or property.'
                        input 'minValue','decimal',title:'Minimum',defaultValue:s.min,required:true
                        input 'maxValue','decimal',title:settings.mode=='universal'?'Maximum (target command units)':'Maximum (Hubitat hue uses 0–100)',defaultValue:s.max,required:true
                        input 'increment','decimal',title:'Output increment',defaultValue:s.step,required:true
                    }
                    input 'sensitivity','decimal',title:'Value change per Hue rotation step',defaultValue:s.scale,required:true
                    input 'acceleration','bool',title:'Apply additional speed-based acceleration',defaultValue:false,submitOnChange:true
                    if (settings.acceleration) {
                        input 'fastThreshold','decimal',title:'Fast rotation threshold (steps/sec)',defaultValue:60,required:true
                        input 'fastMultiplier','decimal',title:'Maximum speed multiplier',defaultValue:3,required:true
                    }
                    input 'wrap','bool',title:'Wrap maximum back to minimum',defaultValue:settings.mode in ['hue','scene'] || (settings.mode=='universal' && settings.universalCommand=='setHue')
                    input 'reverse','bool',title:'Reverse direction',defaultValue:false
                    if (direct()) {
                        input 'timing','enum',title:'When to update devices',options:[live:'While turning (rate limited)',final:'When rotation stops'],defaultValue:settings.mode in ['blinds','scene'] ? 'final':'live'
                        input 'intervalMs','number',title:'Minimum interval between direct commands (ms)',range:'100..5000',defaultValue:250,required:true
                    }
                    input 'idleMs','number',title:'Rotation stop timeout (ms)',range:'300..5000',defaultValue:700,required:true
                } else { input 'reverse','bool',title:'Reverse signed movement',defaultValue:false; paragraph 'Every rotation report produces a signed value, even if identical to the last report.' }
            }
            section('Optional default preference') {
                input 'defaultProfile','bool',title:'Prefer this profile when automatic function selection is used',defaultValue:false
                paragraph 'A specific default selected in Dial behavior or a button layout takes priority.'
            }
            section('Status') {
                paragraph "${virtualDevice() ? 'Virtual device: '+virtualDevice().displayName : 'Virtual device will be created on Done.'}"
                if (usesSharedTarget()) {
                    paragraph "Selected device set: ${parent.targetOptions(getDialId())[parent.selectedTarget(getDialId())] ?: 'None'}"
                    paragraph "Availability: ${availableForTarget() ? 'Selectable' : 'Unavailable — no compatible device in current set'}"
                    paragraph "Compatible devices: ${targetsList().collect { it.displayName }.join(', ') ?: 'None'}"
                    List skipped=(parent.selectedTargetDevices(getDialId()) ?: []).findAll { !sharedCompatible(it) }
                    if (skipped) paragraph "Incompatible devices (skipped): ${skipped.collect { it.displayName }.join(', ')}"
                }
                if (state.error) paragraph state.error
            }
        }
    }
}
def installed() { initialize() }
def updated() {
    if (usesSharedTarget() || state.sharedTargetKey!=null || settings.mode in ['blinds','universal']) { state.pending=null; state.rotating=false; state.ignoreFeedbackUntil=0L; unschedule('finishRotation'); unschedule('flushOutput') }
    else finishRotation()
    initialize()
}
def uninstalled() { unschedule(); unsubscribe(); state.configured=false; parent.profileChanged(getDialId()) }
void initialize() {
    migrateDelivery()
    applyDraftKind()
    unsubscribe(); unschedule(); state.pending=null; state.rotating=false
    if (!settings.dial || !settings.mode || !settings.profileLabel) return
    if (state.profileKind && !functionOptionsFor(profileKind()).containsKey(settings.mode)) {
        state.error='Choose a function supported by this profile type.'
        state.configured=false
        parent.profileChanged(getDialId())
        return
    }
    if (state.profileKind && direct() && !usesSharedTarget() && settings.mode!='universal' &&
        (settings.mode=='scene' ? (1..Math.max(1,Math.min(20,(settings.sceneCount ?: 3) as Integer))).any { !settings["scene${it}"] } : !targetsList())) {
        state.error='Select the required device or scene switches before using this fixed device profile.'
        state.configured=false
        parent.profileChanged(getDialId())
        return
    }
    if (state.copyReview && settings.paused != true) {
        // An unpaused copy is allowed only after its selected direct targets exist.
        boolean missing = direct() && !usesSharedTarget() && (settings.mode == 'scene' ? (1..Math.max(1,Math.min(20,(settings.sceneCount ?: 3) as Integer))).any { !settings["scene${it}"] } : !targetsList())
        if (missing) {
            state.error='Duplicate has no valid direct target (or a scene slot is missing). Review the targets and save again.'
            state.configured=false; parent.profileChanged(getDialId()); return
        }
    }
    app.updateLabel(settings.profileLabel)
    Map s=spec(); Map b=bounds()
    if (!b.valid) { state.error='Invalid range or increment. Percentage and Kelvin profiles require whole-number endpoints and increments. Correct settings before use.'; state.configured=false; parent.profileChanged(getDialId()); return }
    if (settings.mode=='universal' && !universalReady()) { state.error='Select a valid universal target and command; confirm untyped numeric commands and check the synchronization attribute.'; state.configured=false; parent.profileChanged(getDialId()); return }
    state.error=null
    if (settings.mode=='universal') {
        String key="${universalTarget().id}:${settings.universalCommand}"
        if (state.universalKey!=key) { state.exact=null; state.value=null; state.universalKey=key }
    }
    def v
    try { v=virtualDevice() ?: addChildDevice('imdrewsf',"HTDC ${s.driver}",dni(),[label:profileName(),isComponent:false]) }
    catch (Exception ex) { state.error="Could not create HTDC ${s.driver}. Install the matching driver in namespace imdrewsf. ${ex.message}"; state.configured=false; log.warn state.error; parent.profileChanged(getDialId()); return }
    v.setLabel(profileName())
    state.createdMode=settings.mode
    state.configured=true
    if (settings.paused != true) { state.copyReview=false; state.copyFailed=[]; state.copyExpectedTargets=[] }
    BigDecimal initial=state.exact != null ? state.exact as BigDecimal : b.min
    if (state.exact == null && settings.mode in ['brightness','volume','hue','saturation','blinds','generic']) initial=50
    if (state.exact == null && settings.mode in ['heat','cool']) initial=(b.min+b.max)/2
    if (usesSharedTarget()) sharedTargetChanged()
    else {
        updateValue(initial,false,false)
        state.sharedTargetKey=null
        def ref=referenceDevice()
        if (ref && s.attr) { subscribe(ref,s.attr,'referenceChanged'); if (settings.mode=='brightness') subscribe(ref,'switch','referenceChanged'); syncReference() }
    }
    parent.profileChanged(getDialId())
}
Map bounds() {
    Map s=spec(); boolean fixed=settings.mode in ['fan','scene','relative'] || (settings.mode=='universal' && universalEnum())
    BigDecimal lo=(fixed ? s.min : (settings.minValue != null ? settings.minValue:s.min)) as BigDecimal
    BigDecimal hi=(fixed ? s.max : (settings.maxValue != null ? settings.maxValue:s.max)) as BigDecimal
    BigDecimal step=(fixed ? s.step : (settings.increment != null ? settings.increment:s.step)) as BigDecimal
    boolean valid=hi>=lo && step>0 && (hi==lo || step<=hi-lo) && ((settings.sensitivity ?: s.scale) as BigDecimal)>0
    if (settings.mode in ['brightness','volume','hue','saturation','blinds']) valid=valid && lo>=0 && hi<=100
    if (settings.mode in ['brightness','volume','hue','saturation','blinds','ct']) valid=valid && lo.remainder(1G)==0 && hi.remainder(1G)==0 && step.remainder(1G)==0
    if (settings.mode=='ct') valid=valid && lo>=1000 && hi<=20000
    [min:lo,max:hi,step:step,valid:valid]
}
def referenceDevice() {
    if (usesSharedTarget()) {
        if (settings.mode=='universal' ? !universalSyncAttribute() : settings.syncTarget==false) return null
        String attr=spec().attr
        List eligible=targetsList().findAll { attr && it.hasAttribute(attr) }
        String preferred=parent.selectedTargetReferenceId(getDialId())
        return eligible.find { it.id.toString()==preferred } ?: eligible.find { true }
    }
    if (settings.mode=='universal') { def t=universalTarget(); return t && universalSyncAttribute() ? t : null }
    if (settings.syncTarget == false || settings.mode in ['scene','relative','generic']) return null
    List t=targetsList()
    if (settings.mode=='blinds') t=t.findAll { blindCommand(it) && it.hasAttribute(blindProperty()) }
    t.find { it.id.toString()==settings.referenceId?.toString() } ?: t.find { true }
}
void referenceChanged(evt) {
    if (state.rotating || now() < ((state.ignoreFeedbackUntil ?: 0) as Long)) return
    syncReference()
}
BigDecimal readReferenceValue() {
    def ref=referenceDevice(); if (!ref) return null
    String attr=spec().attr; if (!attr) return null
    try {
        def val=ref.currentValue(attr)
        if (settings.mode=='universal' && universalEnum()) { int idx=universalValues().indexOf(val?.toString()); if (idx<0) return null; val=idx }
        if (settings.mode=='brightness' && ref.currentValue('switch')=='off') val=0
        if (settings.mode=='fan') { int idx=fanSpeeds().indexOf(val?.toString()); if (idx<0) return null; val=idx }
        return val!=null ? val as BigDecimal : null
    } catch (Exception ignored) { return null }
}
void syncReference() {
    BigDecimal reported=readReferenceValue()
    if (reported!=null && (state.value==null || reported!=(state.value as BigDecimal))) updateValue(reported,false,false)
}
// Remember values separately for each selected target set, and discard stale
// pending output on configuration changes or asynchronous callbacks.
void sharedTargetChanged() {
    if (!usesSharedTarget()) return
    String key=sharedKey()
    if (state.sharedTargetKey!=key) {
        Map remembered=state.sharedValues ?: [:]
        String old=state.sharedTargetKey?.toString()
        if (old && state.exact!=null) remembered[old]=state.exact.toString()
        // Bound retained state; slot IDs and device membership form the key.
        while (remembered.size()>64) remembered.remove(remembered.keySet().iterator().next())
        state.sharedValues=remembered
        unschedule('finishRotation'); unschedule('flushOutput')
        state.pending=null; state.pendingTargetKey=null; state.rotating=false; state.ignoreFeedbackUntil=0L; state.lastSent=0L
        state.sharedTargetKey=key; state.exact=null; state.value=null
        Map b=bounds()
        BigDecimal initial=remembered[key]!=null ? remembered[key] as BigDecimal : b.min
        if (remembered[key]==null && settings.mode in ['brightness','volume','hue','saturation','blinds']) initial=50G
        if (remembered[key]==null && settings.mode in ['heat','cool']) initial=(b.min+b.max)/2
        BigDecimal reported=readReferenceValue()
        // Publish a single synchronized value, never a transient initial default.
        if (targetsList()) updateValue(reported!=null ? reported : initial,false,false)
        return
    }
    if (state.exact==null && targetsList()) {
        Map b=bounds()
        BigDecimal initial=(state.sharedValues ?: [:])[key]!=null ? (state.sharedValues ?: [:])[key] as BigDecimal : b.min
        if (!(state.sharedValues ?: [:]).containsKey(key) && settings.mode in ['brightness','volume','hue','saturation','blinds']) initial=50G
        if (!(state.sharedValues ?: [:]).containsKey(key) && settings.mode in ['heat','cool']) initial=(b.min+b.max)/2
        BigDecimal reported=readReferenceValue()
        updateValue(reported!=null ? reported : initial,false,false)
    } else if (!state.rotating && now()>=((state.ignoreFeedbackUntil ?: 0) as Long)) syncReference()
}
void sharedReferenceEvent(String id,String attr) {
    if (!usesSharedTarget()) return
    if (state.sharedTargetKey!=sharedKey()) { sharedTargetChanged(); return }
    def ref=referenceDevice()
    if (ref && ref.id.toString()==id && (attr==spec().attr || (settings.mode=='brightness' && attr=='switch'))) referenceChanged(null)
}
void onSelected() { if (usesSharedTarget()) sharedTargetChanged(); if (!state.rotating && now() >= ((state.ignoreFeedbackUntil ?: 0) as Long)) syncReference() }
BigDecimal clamp(BigDecimal n,Map b) { n.max(b.min as BigDecimal).min(b.max as BigDecimal) }
BigDecimal quantize(BigDecimal n,Map b) {
    if (n>=b.max) return b.max
    BigDecimal q=((n-b.min)/b.step).setScale(0,java.math.RoundingMode.HALF_UP)*b.step+b.min
    clamp(q,b)
}
void rotate(Integer delta,Integer duration,String action) {
    if (!profileEnabled()) return
    if (settings.mode=='universal' && !universalReady()) return
    if (usesSharedTarget()) { if (state.sharedTargetKey!=sharedKey() || state.exact==null) sharedTargetChanged(); if (!targetsList()) return }
    int signed=settings.reverse ? -delta : delta
    if (settings.mode=='relative') { virtualDevice()?.publishValue(signed as BigDecimal,true); return }
    Map b=bounds(); if (!b.valid) return
    if (!state.rotating && now() >= ((state.ignoreFeedbackUntil ?: 0) as Long)) syncReference()
    state.rotating=true
    BigDecimal factor=1; BigDecimal speed=duration>0 ? Math.abs(signed)*1000.0/duration : 0
    if (settings.acceleration && duration>0) {
        BigDecimal threshold=((settings.fastThreshold ?: 60) as BigDecimal).max(1G)
        BigDecimal maximum=((settings.fastMultiplier ?: 3) as BigDecimal).max(1G)
        factor=(speed/threshold).max(1G).min(maximum)
    }
    BigDecimal next=((state.exact != null ? state.exact : b.min) as BigDecimal)+signed*((settings.sensitivity ?: spec().scale) as BigDecimal)*factor
    boolean hueCircular=settings.mode=='hue' || (settings.mode=='universal' && settings.universalCommand=='setHue')
    boolean wrapping=settings.wrap != null ? settings.wrap : (settings.mode in ['hue','scene'] || hueCircular)
    if (wrapping && b.max>b.min) {
        // Hue is circular (0 and 100 represent the same color). Discrete modes include both endpoints.
        BigDecimal span=b.max-b.min+(hueCircular ? 0G : b.step)
        if (next<b.min || next>b.max || (hueCircular && next==b.max)) {
            BigDecimal offset=(next-(b.min as BigDecimal)).remainder(span)
            if (offset<0) offset+=span
            next=b.min+offset
        }
    }
    updateValue(next,true,false,wrapping && b.max>b.min)
    runInMillis(Math.max(300,(settings.idleMs ?: 700) as Integer),'finishRotation',[overwrite:true])
}
void updateValue(BigDecimal value,boolean output,boolean force,boolean circular=false) {
    Map b=bounds(); if (!b.valid) return
    BigDecimal exact=circular ? value : clamp(value,b); BigDecimal q=quantize(exact,b)
    if (circular && (settings.mode=='hue' || (settings.mode=='universal' && settings.universalCommand=='setHue')) && q==b.max) q=b.min
    BigDecimal previous=state.value != null ? state.value as BigDecimal : null
    state.exact=exact; state.value=q
    if (force || previous==null || q!=previous || virtualDevice()?.currentValue('value')==null) virtualDevice()?.publishValue(q,force)
    if (output && direct() && (force || previous==null || q!=previous)) {
        state.pending=q
        state.pendingTargetKey=usesSharedTarget() ? sharedKey() : null
        if (settings.timing!='final' && !(settings.timing==null && settings.mode in ['blinds','scene'])) queueOutput()
    }
}
void queueOutput() {
    int interval=Math.max(100,(settings.intervalMs ?: 250) as Integer)
    long elapsed=now()-((state.lastSent ?: 0) as Long)
    if (elapsed>=interval) flushOutput()
    else runInMillis(Math.max(1,(interval-elapsed) as Integer),'flushOutput',[overwrite:true])
}
void finishRotation() {
    state.rotating=false
    unschedule('finishRotation'); unschedule('flushOutput')
    if (state.pending!=null) flushOutput()
}
void flushOutput() {
    if (state.pending==null) return
    BigDecimal v=state.pending as BigDecimal; String pendingKey=state.pendingTargetKey?.toString(); state.pending=null; state.pendingTargetKey=null
    if (usesSharedTarget() && (pendingKey!=sharedKey() || !targetsList())) return
    if (!profileEnabled() || !direct()) return
    state.lastSent=now(); state.ignoreFeedbackUntil=now()+1500L
    if (settings.mode=='scene') {
        def scene=settings["scene${v.intValue()}"]
        if (scene && !scene.deviceNetworkId?.startsWith('htdc-')) { try { scene.on() } catch (Exception ex) { log.warn "HTDC scene ${v} failed" } }
        return
    }
    List outputTargets=targetsList()
    if (usesSharedTarget() && pendingKey!=sharedKey()) return
    outputTargets.each { t ->
        try {
            switch(settings.mode) {
                case 'universal': universalOutput(t,v); break
                case 'brightness': if (v==0) t.off(); else t.setLevel(v.intValue()); break
                case 'volume': t.setVolume(v.intValue()); break
                case 'hue': if (settings.forceSaturation) t.setColor([hue:v,saturation:(settings.hueSaturation ?: 100) as Integer]); else t.setHue(v); break
                case 'saturation': t.setSaturation(v.intValue()); break
                case 'ct': t.setColorTemperature(v.intValue()); break
                case 'blinds':
                    String cmd=blindCommand(t)
                    if (cmd=='setPosition') t.setPosition(v.intValue())
                    else if (cmd=='setTiltLevel') t.setTiltLevel(v.intValue())
                    else if (cmd=='setTilt') t.setTilt(v.intValue())
                    else log.warn "HTDC ${t.displayName}: no supported ${blindProperty()} command"
                    break
                case 'fan': t.setSpeed(fanSpeeds()[v.intValue()]); break
                case 'heat': t.setHeatingSetpoint(v); break
                case 'cool': t.setCoolingSetpoint(v); break
            }
        } catch (Exception ex) { log.warn "HTDC ${settings.mode=='universal' ? settings.universalCommand : settings.mode} command failed for ${t.displayName}: ${ex.message}" }
    }
}
void externalValue(Number n) {
    if (!profileEnabled() || n==null) return
    if (usesSharedTarget()) { if (state.sharedTargetKey!=sharedKey() || state.exact==null) sharedTargetChanged(); if (!targetsList()) return }
    if (settings.mode=='relative') { virtualDevice()?.publishValue(n as BigDecimal,true); return }
    state.rotating=false; unschedule('finishRotation'); unschedule('flushOutput'); state.pending=null
    updateValue(n as BigDecimal,true,true); flushOutput()
}
void discardPendingRotation() {
    state.pending=null; state.pendingTargetKey=null; state.rotating=false
    state.ignoreFeedbackUntil=0L
    unschedule('finishRotation'); unschedule('flushOutput')
}
void cancelMovement() {
    discardPendingRotation()
    if (settings.mode=='blinds' && blindProperty()=='position' && direct()) targetsList().each { t -> try { t.stopPositionChange() } catch (Exception ignored) {} }
}
void nextSpeed() { int n=((state.value ?: 0) as Integer)+1; externalValue(n>=fanSpeeds().size()?0:n) }
void selectThis() { parent.selectProfile(getDialId(),app.id.toString()) }
String modeName() { settings.mode }
String fanValue(Number n) { fanSpeeds()[Math.max(0,Math.min(fanSpeeds().size()-1,n.intValue()))] }
void externalSpeed(String speed) { int i=fanSpeeds().indexOf(speed); if (i>=0) externalValue(i) }
