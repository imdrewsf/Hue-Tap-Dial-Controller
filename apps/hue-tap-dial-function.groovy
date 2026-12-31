/*
 * Hue Tap Dial Function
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
    def t=dynamicKind() ? settings[universalTargetSettingKey()] : outputDevices().find { it.id.toString()==settings.universalExampleId?.toString() }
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
    if (profileSetting('universalSync')==false) return null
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
    if (profileSetting('universalSync')!=false && settings.universalAttribute && !(settings.universalAttribute in ['__auto__','__none__']) && !universalSyncAttribute()) return false
    if (c.unverified && settings[universalConfirmKey()]!=true) return false
    true
}
void universalOutput(t, BigDecimal v) {
    String cmd=settings.universalCommand?.toString(); Map choice=universalChoice()
    if (!universalReady() || !t || !t.hasCommand(cmd) || !sharedCompatible(t)) return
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
        fixedDeviceSet:'enum',universalExampleId:'enum',sceneCount:'number',blindProperty:'enum',tiltPicker:'enum',forceSaturation:'bool',hueSaturation:'number',
        syncTarget:'bool',referenceId:'enum',minValue:'decimal',maxValue:'decimal',increment:'decimal',
        sensitivity:'decimal',acceleration:'bool',fastThreshold:'decimal',fastMultiplier:'decimal',wrap:'bool',
        reverse:'bool',timing:'enum',intervalMs:'number',idleMs:'number']
    Map result = [:]
    schema.each { key, type ->
        def value = profileSetting(key.toString())
        if (key == 'delivery' && value == 'combined') value = 'direct'
        if (value != null) result[key] = [type:type, value:value instanceof Collection ? value.collect { it.toString() } : value]
    }
    result.delivery=[type:'enum',value:direct()?'direct':'virtual']
    result.targetSource=[type:'enum',value:usesSharedTarget()?'shared':'fixed']
    if (settings.mode == 'universal' && usesSharedTarget()) {
        String key=universalTargetSettingKey()
        if (key=='universalSensor') result.universalPicker=[type:'enum',value:'sensor']
        def target=universalTarget()
        if (target) result[key]=[type:'capability.*',value:target.id.toString()]
    } else if (settings.mode=='scene' && direct()) {
        sceneIndices().each { i ->
            def id=settings["sceneMember${i}"]
            if (id) result["sceneMember${i}".toString()]=[type:'enum',value:id.toString()]
        }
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
    state.seedDefaults=[:]
    failed ? "Some settings could not be copied: ${failed.join(', ')}. Reselect them.".toString() : 'Settings copied; verify the target device selections.'
}
String profileKind() {
    if (state.profileKind in ['fixed','dynamic','virtual']) return state.profileKind.toString()
    if (!settings.mode && !settings.delivery && !settings.targetSource) return 'virtual'
    usesSharedTarget() ? 'dynamic' : direct() ? 'fixed' : 'virtual'
}
String profileKindLabel() { [fixed:'Fixed device profile',dynamic:'Dynamic device profile',virtual:'Virtual profile'][profileKind()] }
String profileStateLabel() { settings.paused==true ? 'Paused' : state.configured==true ? (availableForTarget() ? 'Ready' : 'No compatible devices') : 'Needs setup' }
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
// Seed preferences once, not at every editor render or controller update.
void prepareFunction(String mode,String fixedSet=null,Map defaults=null) {
    if (state.createdMode || !functionOptionsFor(profileKind()).containsKey(mode)) return
    app.updateSetting('mode',[type:'enum',value:mode])
    state.preparedMode=mode
    if (profileKind()=='fixed' && fixedSet) app.updateSetting('fixedDeviceSet',[type:'enum',value:fixedSet])
    applyControllerDefaults(mode,defaults)
}
void applyControllerDefaults(String mode,Map supplied=null) {
    if (state.createdMode || state.seededMode==mode || !mode) return
    Map defaults=supplied!=null?supplied:(parent.defaultsFor(mode) ?: [:])
    Map seeded=[:]
    defaults.each { key,entry ->
        String dest=mode=='universal' && key=='syncTarget'?'universalSync':key.toString()
        if (settings[dest]==null) {
            seeded[dest]=entry.value
            app.updateSetting(dest,[type:entry.type.toString(),value:entry.value])
        }
    }
    state.seedDefaults=seeded
    state.seededMode=mode
}
def profileSetting(String key) {
    def saved=settings[key]
    saved!=null?saved:(state.seedDefaults ?: [:])[key]
}
boolean hasCompletedSetup() { state.createdMode!=null || virtualDevice()!=null }
boolean cancelledDraft() { state.cancelledDraft==true }
boolean finalizeDialCopy(Boolean enabled) {
    if (state.copyFailed || (state.copyExpectedTargets ?: []).any { !settings[it] }) return false
    app.updateSetting('paused',[type:'bool',value:!enabled])
    initialize()
    state.configured==true
}
void applyDraftKind() {
    if (state.createdMode || state.profileKind || !(settings.draftKind in ['fixed','dynamic','virtual'])) return
    String kind=settings.draftKind.toString()
    state.profileKind=kind
    app.updateSetting('delivery',[type:'enum',value:kind=='virtual'?'virtual':'direct'])
    app.updateSetting('targetSource',[type:'enum',value:kind=='dynamic'?'shared':'fixed'])
}
boolean profileEnabled() { !cancelledDraft() && settings.paused != true && state.configured == true }
boolean isDefaultProfile() { settings.defaultProfile == true }
Integer selectionButton() { (settings.buttonNumber ?: '0') as Integer }
String selectionGesture() { settings.buttonGesture?.toString() ?: 'initial' }
String dni() { "htdc-profile-${app.id}" }
def virtualDevice() { parent.profileDeviceFor(getDialId(),dni()) }
// The old combined setting had exactly the same behavior as direct.
// Keep the alias at runtime until a previously installed profile is opened or saved.
boolean direct() {
    if (state.profileKind=='virtual') return false
    if (state.profileKind in ['fixed','dynamic']) return settings.mode=='universal' || spec().cap!=null
    settings.mode=='universal' || (settings.delivery in ['direct','combined'] && spec().cap != null)
}
void migrateDelivery() {
    if (settings.delivery == 'combined') {
        try { app.updateSetting('delivery',[type:'enum',value:'direct']) }
        catch (Exception ex) { log.warn "Unable to migrate legacy output preference: ${ex.message}" }
    }
}
boolean dynamicKind() { state.profileKind ? state.profileKind=='dynamic' : settings.targetSource=='shared' }
boolean supportsSharedTarget() { settings.mode && !(settings.mode in ['scene','relative','generic']) && spec().cap != null }
boolean usesSharedTarget() { dynamicKind() && settings.mode && !(settings.mode in ['scene','relative','generic']) && (settings.mode=='universal' || direct()) }
boolean usesDeviceSet() { direct() && settings.mode!=null }
String outputSetId() { dynamicKind() ? parent.selectedTarget(getDialId()) : settings.fixedDeviceSet?.toString() }
List outputDevices() { parent.slotDevices(getDialId(),outputSetId()) ?: [] }
List sceneIndices() { (1..Math.max(1,Math.min(20,(settings.sceneCount ?: 3) as Integer))).toList() }
def sceneDevice(Integer index,List devices=null) {
    String id=settings["sceneMember${index}"]?.toString()
    (devices!=null?devices:outputDevices()).find { it.id.toString()==id && it.hasCommand('on') }
}
boolean sceneReady(List devices=null) { List members=devices!=null?devices:outputDevices();sceneIndices().every { sceneDevice(it as Integer,members)!=null } }
boolean sharedCompatible(t) {
    if (!t || t.deviceNetworkId?.startsWith('htdc-')) return false
    if (settings.mode=='universal') {
        Map template=universalChoice(); Map candidate=universalCommandsFor(t)[settings.universalCommand?.toString()] ?: [:]
        if (!universalReady() || !template.kind || candidate.kind!=template.kind) return false
        if (candidate.unverified && t.id.toString()!=universalTarget()?.id?.toString()) return false
        return template.kind!='enum' || candidate.values==template.values
    }
    switch(settings.mode) {
        case 'scene': return t.hasCommand('on')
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
List sharedCandidates() { outputDevices().findAll { sharedCompatible(it) } }
// Every direct profile uses its own or the active named device set.
boolean availableForDeviceSet(String candidate) {
    if (!usesDeviceSet()) return true
    if (!usesSharedTarget()) return settings.mode=='scene' ? sceneReady() : !sharedCandidates().isEmpty()
    (parent.slotDevices(getDialId(),candidate) ?: []).any { sharedCompatible(it) }
}
boolean availableForTarget() {
    if (!usesDeviceSet()) return true
    Map ctx=targetContext()
    settings.mode=='scene' ? sceneReady(ctx.devices as List) : !compatibleTargets(ctx).isEmpty()
}
String sharedKey() { parent.targetSetKey(getDialId(),outputSetId()) ?: '' }
List targetsList() { usesDeviceSet() ? sharedCandidates() : [] }
// Local per-operation snapshot. DeviceWrapper objects are never cached in
// persistent state, and scheduled output obtains a fresh snapshot.
Map targetContext() {
    usesDeviceSet() ? parent.profileTargetContext(getDialId(),settings.fixedDeviceSet?.toString(),dynamicKind()) : [key:'',devices:[],referenceId:null]
}
List compatibleTargets(Map ctx) { (ctx.devices ?: []).findAll { sharedCompatible(it) } }

def mainPage() {
    if (cancelledDraft()) return dynamicPage(name:'mainPage',title:'Profile creation cancelled',install:true,uninstall:true) {
        section {
            paragraph 'This unfinished profile will be removed when you return to the controller. No device commands will be sent.'
            href(name:'returnProfiles',url:"/installedapp/configure/${parent.controllerAppId()}/functionsPage",title:'Back to Function profiles')
        }
    }
    migrateDelivery()
    applyDraftKind()
    if (settings.mode && !state.copyReview) applyControllerDefaults(settings.mode.toString())
    Map s=spec()
    String kind=profileKind()
    boolean orphanDraft=!state.createdMode && !state.profileKind && !state.copyReview
    dynamicPage(name:'mainPage',title:"${profileKindLabel()} · 0.5.24 beta",install:true,uninstall:true) {
        section('Function profile') {
            if (state.copyReview) {
                paragraph 'Duplicated profile: check its devices and settings, then turn off Pause and select Done. Configure its button assignments separately in the controller.'
                if (state.copyFailed) paragraph "Settings requiring review: ${state.copyFailed.join(', ')}"
                List missing=(state.copyExpectedTargets ?: []).findAll { !settings[it] }
                if (missing) paragraph "Reselect target devices: ${missing.join(', ')}"
            }
            input 'profileLabel','text',title:'Profile name',required:false,submitOnChange:true
            if (settings.dial) paragraph "Tap Dial: ${parent.dialOptions()[settings.dial] ?: settings.dial}"
            else input 'dial','enum',title:'Tap Dial',options:parent.dialOptions(),required:false,submitOnChange:true
            if (orphanDraft) {
                input 'draftKind','enum',title:'Profile type',options:[fixed:'Fixed device profile',dynamic:'Dynamic device profile',virtual:'Virtual profile'],defaultValue:kind,required:false,submitOnChange:true
                paragraph 'Choose the type of this unfinished profile.'
            } else {
                paragraph "Profile type: ${profileKindLabel()}"
                paragraph parent.profileTypeHelp(kind)
                if (state.createdMode || state.preparedMode) paragraph "Function: ${types()[settings.mode]}. Create another profile to use a different function or type."
                else input 'mode','enum',title:'Function type',options:functionOptionsFor(kind),required:false,submitOnChange:true
            }
            input 'paused','bool',title:'Pause this profile',defaultValue:false,submitOnChange:true
        }
        if (settings.mode && !orphanDraft) {
            section(kind=='fixed'?'Devices to control':kind=='dynamic'?'Dynamic device profile settings':'Virtual output settings') {
                if (kind=='dynamic') paragraph 'The dial adjusts compatible devices in the selected device set. Choose the function settings here; choose devices separately under Device sets in the controller.'
                else if (kind=='virtual') paragraph 'This profile reports a value through its virtual device. It does not control physical devices directly.'
                else paragraph 'This profile always controls its assigned device set, regardless of the selected dynamic device set.'
                if (settings.mode == 'fan') input 'fanOptions','enum',title:'Supported speeds (fixed order)',options:['off','low','medium-low','medium','medium-high','high','auto'],multiple:true,defaultValue:['off','low','medium','high'],submitOnChange:true
                if (direct() && kind=='fixed') {
                    Map choices=parent.targetOptions(getDialId())
                    String saved=settings.fixedDeviceSet?.toString()
                    if (saved && !choices.containsKey(saved)) choices[saved]='Unavailable device set'
                    input 'fixedDeviceSet','enum',title:'Fixed device set',options:choices,required:false,submitOnChange:true
                    paragraph 'Create or edit named device sets in Device sets on the controller. A fixed profile never changes the selected dynamic device set.'
                }
                if (settings.mode=='universal') {
                    if (usesSharedTarget()) input universalTargetSettingKey(),'capability.*',title:'Example device (choose a compatible command)',multiple:false,required:false,submitOnChange:true,showFilter:true
                    else input 'universalExampleId','enum',title:'Example device from fixed device set',options:outputDevices().collectEntries { [(it.id.toString()):it.displayName] },required:false,submitOnChange:true
                    if (universalTarget()) {
                        input 'universalUntyped','bool',title:'Show custom setters with missing parameter metadata (advanced)',defaultValue:false,submitOnChange:true
                        Map choices=universalCommands()
                        Map options=choices.collectEntries { name,c -> [(name.toString()):"${c.label} — ${name}(${c.kind=='enum'?'choice':'number'})${c.unverified?' [verify signature]':''}"] }
                        if (options) input 'universalCommand','enum',title:'Property to control / device command',options:options,required:false,submitOnChange:true
                        else paragraph 'No compatible single-value commands were found on this device.'
                        Map choice=universalChoice()
                        if (choice.kind) {
                            if (choice.unverified) input universalConfirmKey(),'bool',title:'I verified that the selected command accepts one numeric argument',defaultValue:false,required:false,submitOnChange:true
                            if (choice.kind=='enum') paragraph "Dial positions (0-based): ${choice.values.join(' → ')}. Order is defined by the device driver."
                            input 'universalSync','bool',title:'Synchronize with the device’s current value',defaultValue:(profileSetting('universalSync')!=null?profileSetting('universalSync'):true),submitOnChange:true
                            if (profileSetting('universalSync')!=false) {
                                Map attrs=['__auto__':'Automatic (match command to attribute)','__none__':'No synchronization attribute']
                                universalAttributes().each { a -> attrs[a]=a }
                                input 'universalAttribute','enum',title:'Synchronization attribute',options:attrs,defaultValue:'__auto__',required:false,submitOnChange:true
                                if (usesDeviceSet()) paragraph 'The device set’s preferred reference is used if it supports the command and selected synchronization attribute. Otherwise a compatible device in the set is used.'
                                String attr=universalSyncAttribute()
                                if (attr) paragraph "Reading ${attr}: ${universalTarget().currentValue(attr)}. The attribute must report a number or matching choice."
                                else paragraph 'No matching attribute; the virtual endpoint will maintain its own value. Select an attribute manually if available.'
                            }
                            paragraph "Output: ${settings.universalCommand}(${choice.kind=='enum'?'selected choice':'dial value'}). Confirm the safe value range for this device before rotating."
                        }
                    } else paragraph 'Select a physical or independently installed virtual target. HTDC-generated targets are excluded to prevent loops.'
                } else if (settings.mode == 'scene') {
                    input 'sceneCount','number',title:'Number of scene slots (1–20)',range:'1..20',defaultValue:3,required:false,submitOnChange:true
                    if (direct()) sceneIndices().each { i -> input "sceneMember${i}",'enum',title:"Slot ${i}: scene switch from fixed device set",options:outputDevices().findAll { it.hasCommand('on') }.collectEntries { [(it.id.toString()):it.displayName] },required:false,submitOnChange:true }
                } else if (direct()) {
                    if (settings.mode == 'blinds') {
                        input 'blindProperty','enum',title:'Property to control',options:[position:'Position (raise/lower)',tilt:'Tilt (slat angle)'],defaultValue:'position',required:false,submitOnChange:true
                        paragraph 'The virtual shade position represents the selected property. Synchronization reads that property from the physical device.'
                    }
                    if (settings.mode=='blinds') targetsList().each { t ->
                        String cmd=blindCommand(t)
                        if (!cmd) paragraph "Warning: ${t.displayName} has no supported ${blindProperty()} command. This target will be skipped."
                        else if (!t.hasAttribute(blindProperty())) paragraph "Warning: ${t.displayName} supports ${cmd} but does not report ${blindProperty()}; reference synchronization is unavailable for this target."
                        else paragraph "${t.displayName}: ${cmd}() / ${blindProperty()}"
                    }
                    if (settings.mode == 'hue') {
                        input 'forceSaturation','bool',title:'Set saturation with every hue change',defaultValue:false,submitOnChange:true
                        if (settings.forceSaturation) input 'hueSaturation','number',title:'Color saturation (%)',range:'1..100',defaultValue:100,required:false,submitOnChange:true
                    }
                    if (settings.mode in ['heat','cool']) paragraph "Use the hub's temperature scale (${location.temperatureScale}); adjust range accordingly."
                    input 'syncTarget','bool',title:'Start adjustments from the device’s current value',defaultValue:(profileSetting('syncTarget')!=null?profileSetting('syncTarget'):true),submitOnChange:true
                    if (usesDeviceSet() && profileSetting('syncTarget') != false) paragraph 'Uses the device set’s reference when it can report this function. Otherwise, uses the first compatible device that reports the value.'
                    paragraph 'Companion-created devices are excluded as direct targets to prevent loops.'
                }
            }
            if (settings.mode!='relative' && (settings.mode!='universal' || universalChoice().kind)) section('Rotation behavior') {
                if (settings.mode != 'relative') {
                    if (!(settings.mode in ['scene','fan']) && !(settings.mode=='universal' && universalEnum())) {
                        if (settings.mode=='universal') paragraph 'Confirm the minimum, maximum and increment in the target command’s native units, especially after changing the target or property.'
                        input 'minValue','decimal',title:'Minimum',defaultValue:(profileSetting('minValue')!=null?profileSetting('minValue'):s.min),required:false,submitOnChange:true
                        input 'maxValue','decimal',title:settings.mode=='universal'?'Maximum (command units)':'Maximum',defaultValue:(profileSetting('maxValue')!=null?profileSetting('maxValue'):s.max),required:false,submitOnChange:true
                        input 'increment','decimal',title:'Output increment',defaultValue:(profileSetting('increment')!=null?profileSetting('increment'):s.step),required:false,submitOnChange:true
                    }
                    input 'sensitivity','decimal',title:'Value change per Hue rotation step',defaultValue:(profileSetting('sensitivity')!=null?profileSetting('sensitivity'):s.scale),required:false,submitOnChange:true
                    input 'acceleration','bool',title:'Apply additional speed-based acceleration',defaultValue:(profileSetting('acceleration')!=null?profileSetting('acceleration'):false),submitOnChange:true
                    if (profileSetting('acceleration')) {
                        input 'fastThreshold','decimal',title:'Fast rotation threshold (steps/sec)',defaultValue:(profileSetting('fastThreshold')!=null?profileSetting('fastThreshold'):60),required:false,submitOnChange:true
                        input 'fastMultiplier','decimal',title:'Maximum speed multiplier',defaultValue:(profileSetting('fastMultiplier')!=null?profileSetting('fastMultiplier'):3),required:false,submitOnChange:true
                    }
                    input 'wrap','bool',title:'Wrap maximum back to minimum',defaultValue:(profileSetting('wrap')!=null?profileSetting('wrap'):settings.mode in ['hue','scene'] || (settings.mode=='universal' && settings.universalCommand=='setHue')),submitOnChange:true
                    input 'reverse','bool',title:'Reverse direction',defaultValue:(profileSetting('reverse')!=null?profileSetting('reverse'):false),submitOnChange:true
                }
            }
            if (settings.mode!='relative' && (settings.mode!='universal' || universalChoice().kind)) section('Command delivery and rotation stop') {
                    if (direct()) {
                        input 'timing','enum',title:'When to update devices',options:[live:'While turning (rate limited)',final:'When rotation stops'],defaultValue:(profileSetting('timing')!=null?profileSetting('timing'):settings.mode in ['blinds','scene'] ? 'final':'live'),submitOnChange:true
                        input 'intervalMs','number',title:'Minimum interval between direct commands (ms)',range:'100..5000',defaultValue:(profileSetting('intervalMs')!=null?profileSetting('intervalMs'):250),required:false,submitOnChange:true
                    }
                    input 'idleMs','number',title:'Rotation stop timeout (ms)',range:'300..5000',defaultValue:(profileSetting('idleMs')!=null?profileSetting('idleMs'):700),required:false,submitOnChange:true
            }
            if (settings.mode=='relative') section('Signed movement') { input 'reverse','bool',title:'Reverse signed movement',defaultValue:(profileSetting('reverse')!=null?profileSetting('reverse'):false),submitOnChange:true }

            section(hideable:true,hidden:true,'Restore starting settings') {
                input 'restoreStartingSettings','button',title:'Restore controller defaults for this function',submitOnChange:true
                paragraph 'Changes this profile’s rotary settings only. Save the profile to apply them.'
            }
            section('Status') {
                paragraph "${virtualDevice() ? 'Virtual device: '+virtualDevice().displayName : 'Virtual device will be created on Done.'}"
                if (usesDeviceSet()) {
                    paragraph "Output device set: ${parent.targetOptions(getDialId())[outputSetId()] ?: 'None'}"
                    paragraph "Availability: ${availableForTarget() ? 'Selectable' : 'Unavailable: no compatible device or incomplete scene slots'}"
                    paragraph "Compatible devices: ${targetsList().collect { it.displayName }.join(', ') ?: 'None'}"
                    List skipped=outputDevices().findAll { !sharedCompatible(it) }
                    if (skipped) paragraph "Incompatible devices (skipped): ${skipped.collect { it.displayName }.join(', ')}"
                }
                if (state.error) paragraph state.error
            }
        }
        section('Finish or exit') {
            paragraph 'Select Done to apply the settings and return to the controller.'
            if (!hasCompletedSetup()) input 'cancelProfileCreation','button',title:'Cancel profile creation',submitOnChange:true
            href(name:'returnProfiles',url:"/installedapp/configure/${parent.controllerAppId()}/functionsPage",title:'Back to Function profiles',description:'Return without completing an unfinished profile. Use Cancel profile creation to discard it.')
        }
    }
}
def installed() { initialize() }
def updated() {
    if (usesDeviceSet() || state.sharedTargetKey!=null || settings.mode in ['blinds','universal']) { state.pending=null; state.rotating=false; state.ignoreFeedbackUntil=0L; unschedule('finishRotation'); unschedule('flushOutput');clearRotationJobs() }
    else finishRotation()
    initialize()
}
def uninstalled() {
    unschedule(); unsubscribe(); state.configured=false
    parent.removeProfileDeviceFor(getDialId(),dni())
    parent.profileChanged(getDialId())
}
void initialize() {
    if (cancelledDraft()) return
    migrateDelivery()
    applyDraftKind()
    unsubscribe(); unschedule(); state.pending=null; state.rotating=false;state.rotationJob=false;state.outputJob=false;state.rotationDeadline=null
    if (!settings.dial || !settings.mode || !settings.profileLabel) { state.configured=false;state.error='Select a Tap Dial, function and profile name before use.';return }
    if (state.profileKind && !functionOptionsFor(profileKind()).containsKey(settings.mode)) {
        state.error='Choose a function supported by this profile type.'
        state.configured=false
        parent.profileChanged(getDialId())
        return
    }
    if (direct() && !usesSharedTarget() && !availableForTarget()) {
        state.error='Choose a fixed device set with compatible devices and complete any scene or universal command settings.'
        state.configured=false; parent.profileChanged(getDialId()); return
    }
    app.updateLabel(settings.profileLabel)
    Map s=spec(); Map b=bounds()
    if (!b.valid) { state.error='Invalid range or increment. Percentage and Kelvin profiles require whole-number endpoints and increments. Correct settings before use.'; state.configured=false; parent.profileChanged(getDialId()); return }
    if (settings.mode=='universal' && !universalReady()) { state.error='Select a valid universal target and command; confirm untyped numeric commands and check the synchronization attribute.'; state.configured=false; parent.profileChanged(getDialId()); return }
    state.error=null
    if (settings.mode=='universal') {
        String key="${universalTarget().id}:${settings.universalCommand}:${settings.universalAttribute}:${universalValues().join(',')}"
        if (state.universalKey!=key) { state.exact=null; state.value=null; state.sharedValues=[:]; state.sharedTargetKey=null; state.universalKey=key }
    }
    def v
    try { v=parent.ensureProfileDeviceFor(getDialId(),dni(),"HTDC ${s.driver}",profileName()) }
    catch (Exception ex) { state.error="Could not create HTDC ${s.driver}. Install the matching driver in namespace imdrewsf. ${ex.message}"; state.configured=false; log.warn state.error; parent.profileChanged(getDialId()); return }
    state.createdMode=settings.mode
    state.configured=true
    if (settings.paused != true) { state.copyReview=false; state.copyFailed=[]; state.copyExpectedTargets=[] }
    BigDecimal initial=state.exact != null ? state.exact as BigDecimal : b.min
    if (state.exact == null && settings.mode in ['brightness','volume','hue','saturation','blinds','generic']) initial=50
    if (state.exact == null && settings.mode in ['heat','cool']) initial=(b.min+b.max)/2
    if (usesDeviceSet()) sharedTargetChanged()
    else { updateValue(initial,false,false); state.sharedTargetKey=null }
    parent.profileChanged(getDialId())
}
Map bounds() {
    Map s=spec(); boolean fixed=settings.mode in ['fan','scene','relative'] || (settings.mode=='universal' && universalEnum())
    BigDecimal lo=(fixed ? s.min : (profileSetting('minValue') != null ? profileSetting('minValue'):s.min)) as BigDecimal
    BigDecimal hi=(fixed ? s.max : (profileSetting('maxValue') != null ? profileSetting('maxValue'):s.max)) as BigDecimal
    BigDecimal step=(fixed ? s.step : (profileSetting('increment') != null ? profileSetting('increment'):s.step)) as BigDecimal
    boolean valid=hi>=lo && step>0 && (hi==lo || step<=hi-lo) && ((profileSetting('sensitivity') ?: s.scale) as BigDecimal)>0
    if (settings.mode in ['brightness','volume','hue','saturation','blinds']) valid=valid && lo>=0 && hi<=100
    if (settings.mode in ['brightness','volume','hue','saturation','blinds','ct']) valid=valid && lo.remainder(1G)==0 && hi.remainder(1G)==0 && step.remainder(1G)==0
    if (settings.mode=='ct') valid=valid && lo>=1000 && hi<=20000
    [min:lo,max:hi,step:step,valid:valid]
}
// A reference must report a usable value, not merely advertise an attribute.
BigDecimal referenceValueFor(ref) {
    if (!ref) return null
    String attr=spec().attr; if (!attr) return null
    try {
        def val=ref.currentValue(attr)
        if (settings.mode=='universal' && universalEnum()) { int idx=universalValues().indexOf(val?.toString()); if (idx<0) return null; val=idx }
        if (settings.mode=='brightness' && ref.currentValue('switch')=='off') val=0
        if (settings.mode=='fan') { int idx=fanSpeeds().indexOf(val?.toString()); if (idx<0) return null; val=idx }
        return val!=null ? val as BigDecimal : null
    } catch (Exception ignored) { return null }
}
boolean referenceEnabled() {
    usesDeviceSet() && !(settings.mode in ['scene','relative','generic']) &&
        (settings.mode=='universal' ? !!universalSyncAttribute() : profileSetting('syncTarget')!=false)
}
List referenceEventAttributes() {
    if (!referenceEnabled()) return []
    String attr=spec().attr
    attr ? (settings.mode=='brightness'?[attr,'switch']:[attr]) : []
}
def referenceDevice() {
    if (!referenceEnabled()) return null
    Map ctx=targetContext()
    String attr=spec().attr
    List eligible=compatibleTargets(ctx).findAll { attr && it.hasAttribute(attr) }
    String preferred=ctx.referenceId
    eligible.find { it.id.toString()==preferred && referenceValueFor(it)!=null } ?: eligible.find { referenceValueFor(it)!=null }
}
void referenceChanged(evt) {
    if (state.rotating || now() < ((state.ignoreFeedbackUntil ?: 0) as Long)) return
    syncReference()
}
BigDecimal readReferenceValue(Map ctx=null,List candidates=null) {
    if (!referenceEnabled()) return null
    if (ctx==null) ctx=targetContext()
    if (candidates==null) candidates=compatibleTargets(ctx)
    String attr=spec().attr
    if (!attr) return null
    List eligible=candidates.findAll { it.hasAttribute(attr) }
    def preferred=eligible.find { it.id.toString()==ctx.referenceId }
    if (preferred) {
        BigDecimal result=referenceValueFor(preferred)
        if (result!=null) return result
    }
    for (def ref in eligible) {
        if (preferred && ref.id.toString()==preferred.id.toString()) continue
        BigDecimal result=referenceValueFor(ref)
        if (result!=null) return result
    }
    null
}
void syncReference(Map ctx=null,List candidates=null) {
    BigDecimal reported=readReferenceValue(ctx,candidates)
    if (reported!=null && (state.value==null || reported!=(state.value as BigDecimal))) updateValue(reported,false,false)
}
// Remember values separately for each selected target set, and discard stale
// pending output on configuration changes or asynchronous callbacks.
void sharedTargetChanged(Map ctx=null,List candidates=null) {
    if (!usesDeviceSet()) return
    if (ctx==null) ctx=targetContext()
    if (candidates==null) candidates=compatibleTargets(ctx)
    String key=ctx.key ?: ''
    if (state.sharedTargetKey!=key) {
        Map remembered=state.sharedValues ?: [:]
        String old=state.sharedTargetKey?.toString()
        if (old && state.exact!=null) remembered[old]=state.exact.toString()
        // Bound retained state; slot IDs and device membership form the key.
        while (remembered.size()>64) remembered.remove(remembered.keySet().iterator().next())
        state.sharedValues=remembered
        clearRotationJobs()
        state.pending=null; state.pendingTargetKey=null; state.rotating=false; state.ignoreFeedbackUntil=0L; state.lastSent=0L
        state.sharedTargetKey=key; state.exact=null; state.value=null
        Map b=bounds()
        BigDecimal initial=remembered[key]!=null ? remembered[key] as BigDecimal : b.min
        if (remembered[key]==null && settings.mode in ['brightness','volume','hue','saturation','blinds']) initial=50G
        if (remembered[key]==null && settings.mode in ['heat','cool']) initial=(b.min+b.max)/2
        BigDecimal reported=readReferenceValue(ctx,candidates)
        // Publish a single synchronized value, never a transient initial default.
        if (candidates) updateValue(reported!=null ? reported : initial,false,false)
        return
    }
    if (state.exact==null && candidates) {
        Map b=bounds()
        BigDecimal initial=(state.sharedValues ?: [:])[key]!=null ? (state.sharedValues ?: [:])[key] as BigDecimal : b.min
        if (!(state.sharedValues ?: [:]).containsKey(key) && settings.mode in ['brightness','volume','hue','saturation','blinds']) initial=50G
        if (!(state.sharedValues ?: [:]).containsKey(key) && settings.mode in ['heat','cool']) initial=(b.min+b.max)/2
        BigDecimal reported=readReferenceValue(ctx,candidates)
        updateValue(reported!=null ? reported : initial,false,false)
    } else if (!state.rotating && now()>=((state.ignoreFeedbackUntil ?: 0) as Long)) syncReference(ctx,candidates)
}
void sharedReferenceEvent(String id,String attr) {
    // Reject feedback and unrelated attributes before crossing into the parent.
    if (state.rotating || now()<((state.ignoreFeedbackUntil ?: 0) as Long)) return
    if (!referenceEnabled() || !(attr==spec().attr || (settings.mode=='brightness' && attr=='switch'))) return
    Map ctx=targetContext()
    if (!(ctx.devices ?: []).any { it.id.toString()==id }) return
    List candidates=compatibleTargets(ctx)
    if (!candidates.any { it.id.toString()==id }) return
    if (state.sharedTargetKey!=ctx.key || state.exact==null) sharedTargetChanged(ctx,candidates)
    else syncReference(ctx,candidates)
}
void onSelected() { if (usesDeviceSet()) sharedTargetChanged() }
BigDecimal clamp(BigDecimal n,Map b) { n.max(b.min as BigDecimal).min(b.max as BigDecimal) }
BigDecimal quantize(BigDecimal n,Map b) {
    if (n>=b.max) return b.max
    BigDecimal q=((n-b.min)/b.step).setScale(0,java.math.RoundingMode.HALF_UP)*b.step+b.min
    clamp(q,b)
}
boolean rotate(Integer delta,Integer duration,String action) {
    if (!profileEnabled()) return false
    if (settings.mode=='universal' && !universalReady()) return false
    boolean directProfile=usesDeviceSet()
    Map ctx=directProfile?targetContext():null
    List candidates=directProfile?compatibleTargets(ctx):[]
    boolean initialized=false
    if (directProfile) {
        if (!candidates || (settings.mode=='scene' && !sceneReady(ctx.devices as List))) return false
        if (state.sharedTargetKey!=ctx.key || state.exact==null) { sharedTargetChanged(ctx,candidates);initialized=true }
    }
    int signed=profileSetting('reverse') ? -delta : delta
    if (settings.mode=='relative') { virtualDevice()?.publishValue(signed as BigDecimal,true); return true }
    Map b=bounds(); if (!b.valid) return false
    if (directProfile && !initialized && !state.rotating && now() >= ((state.ignoreFeedbackUntil ?: 0) as Long)) syncReference(ctx,candidates)
    state.rotating=true
    BigDecimal factor=1; BigDecimal speed=duration>0 ? Math.abs(signed)*1000.0/duration : 0
    if (profileSetting('acceleration') && duration>0) {
        BigDecimal threshold=((profileSetting('fastThreshold') ?: 60) as BigDecimal).max(1G)
        BigDecimal maximum=((profileSetting('fastMultiplier') ?: 3) as BigDecimal).max(1G)
        factor=(speed/threshold).max(1G).min(maximum)
    }
    BigDecimal next=((state.exact != null ? state.exact : b.min) as BigDecimal)+signed*((profileSetting('sensitivity') ?: spec().scale) as BigDecimal)*factor
    boolean hueCircular=settings.mode=='hue' || (settings.mode=='universal' && settings.universalCommand=='setHue')
    boolean wrapping=profileSetting('wrap') != null ? profileSetting('wrap') : (settings.mode in ['hue','scene'] || hueCircular)
    if (wrapping && b.max>b.min) {
        // Hue is circular (0 and 100 represent the same color). Discrete modes include both endpoints.
        BigDecimal span=b.max-b.min+(hueCircular ? 0G : b.step)
        if (next<b.min || next>b.max || (hueCircular && next==b.max)) {
            BigDecimal offset=(next-(b.min as BigDecimal)).remainder(span)
            if (offset<0) offset+=span
            next=b.min+offset
        }
    }
    updateValue(next,true,false,wrapping && b.max>b.min,ctx?.key?.toString(),b)
    int idle=Math.max(300,(profileSetting('idleMs') ?: 700) as Integer)
    state.rotationDeadline=now()+idle
    if (state.rotationJob!=true) {
        state.rotationJob=true;runInMillis(idle,'rotationStopped',[overwrite:true])
    }
    true
}
void updateValue(BigDecimal value,boolean output,boolean force,boolean circular=false,String targetKey=null,Map suppliedBounds=null) {
    Map b=suppliedBounds ?: bounds(); if (!b.valid) return
    BigDecimal exact=circular ? value : clamp(value,b); BigDecimal q=quantize(exact,b)
    if (circular && (settings.mode=='hue' || (settings.mode=='universal' && settings.universalCommand=='setHue')) && q==b.max) q=b.min
    BigDecimal previous=state.value != null ? state.value as BigDecimal : null
    state.exact=exact; state.value=q
    if (force || previous==null || q!=previous || virtualDevice()?.currentValue('value')==null) virtualDevice()?.publishValue(q,force)
    if (output && direct() && (force || previous==null || q!=previous)) {
        state.pending=q
        state.pendingTargetKey=usesDeviceSet() ? (targetKey!=null?targetKey:sharedKey()) : null
        if (profileSetting('timing')!='final' && !(profileSetting('timing')==null && settings.mode in ['blinds','scene'])) queueOutput()
    }
}
void queueOutput() {
    int interval=Math.max(100,(profileSetting('intervalMs') ?: 250) as Integer)
    long elapsed=now()-((state.lastSent ?: 0) as Long)
    if (elapsed>=interval) flushOutput()
    else if (state.outputJob!=true) {
        state.outputJob=true;runInMillis(Math.max(1,(interval-elapsed) as Integer),'flushQueuedOutput',[overwrite:true])
    }
}
void flushQueuedOutput() { state.outputJob=false; if (state.pending!=null) queueOutput() }
void rotationStopped() {
    long remaining=((state.rotationDeadline ?: 0) as Long)-now()
    if (remaining>0) { runInMillis(remaining as Integer,'rotationStopped',[overwrite:true]);return }
    finishRotation()
}
void clearRotationJobs() {
    if (state.rotationJob==true) unschedule('rotationStopped')
    if (state.outputJob==true) unschedule('flushQueuedOutput')
    state.rotationJob=false;state.outputJob=false;state.rotationDeadline=null
    // Legacy callbacks from the prior driver are harmless once pending is cleared.
}
void finishRotation() {
    if (!state.rotating && state.pending==null && state.rotationJob!=true && state.outputJob!=true) return
    state.rotating=false;clearRotationJobs()
    if (state.pending!=null) flushOutput()
}
void flushOutput() {
    if (state.outputJob==true) { unschedule('flushQueuedOutput');state.outputJob=false }
    if (state.pending==null) return
    BigDecimal v=state.pending as BigDecimal; String pendingKey=state.pendingTargetKey?.toString(); state.pending=null; state.pendingTargetKey=null
    if (!profileEnabled() || !direct()) return
    Map ctx=targetContext()
    if (pendingKey!=ctx.key) return
    List outputTargets=compatibleTargets(ctx)
    if (!outputTargets || (settings.mode=='scene' && !sceneReady(ctx.devices as List))) return
    state.lastSent=now(); state.ignoreFeedbackUntil=now()+1500L
    if (settings.mode=='scene') {
        def scene=sceneDevice(v.intValue(),ctx.devices as List)
        if (scene && !scene.deviceNetworkId?.startsWith('htdc-')) { try { scene.on() } catch (Exception ex) { log.warn "HTDC scene ${v} failed" } }
        return
    }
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
    Map ctx=usesDeviceSet()?targetContext():null
    if (ctx!=null) {
        List candidates=compatibleTargets(ctx)
        if (!candidates || (settings.mode=='scene' && !sceneReady(ctx.devices as List))) return
        if (state.sharedTargetKey!=ctx.key || state.exact==null) sharedTargetChanged(ctx,candidates)
    }
    if (settings.mode=='relative') { virtualDevice()?.publishValue(n as BigDecimal,true); return }
    state.rotating=false; clearRotationJobs();state.pending=null;state.pendingTargetKey=null
    updateValue(n as BigDecimal,true,true,false,ctx?.key?.toString()); flushOutput()
}
void discardPendingRotation() {
    state.pending=null; state.pendingTargetKey=null; state.rotating=false
    state.ignoreFeedbackUntil=0L
    clearRotationJobs()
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

void appButtonHandler(String name) {
    if (name=='cancelProfileCreation') {
        if (!hasCompletedSetup()) { state.cancelledDraft=true;state.configured=false;discardPendingRotation() }
        return
    }
    if (name!='restoreStartingSettings' || !settings.mode) return
    String mode=settings.mode.toString()
    Map custom=parent.defaultsFor(mode) ?: [:]
    Map built=parent.builtinDefaults(mode) ?: [:]
    Map schema=parent.defaultsSchema()
    Map seeded=[:]
    built.each { k,v ->
        String dest=mode=='universal' && k=='syncTarget'?'universalSync':k.toString()
        Map entry=custom[k] ?: [type:schema[k],value:v]
        seeded[dest]=entry.value;app.updateSetting(dest,entry)
    }
    state.seedDefaults=seeded
}
