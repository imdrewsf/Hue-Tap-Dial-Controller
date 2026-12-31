/*
 * Hue Tap Dial Controller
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

definition(name: 'Hue Tap Dial Controller', namespace: 'imdrewsf', author: 'Andrew Peck',
    description: 'Use Hue Bridge rotary controls as universal Hubitat inputs.', category: 'Convenience', singleInstance: false)
preferences {
    page(name:'mainPage')
    page(name:'bridgePage')
    page(name:'dialPage')
    page(name:'functionsPage')
    page(name:'setupPage')
    page(name:'deviceSetsPage')
    page(name:'deviceSetPage')
    page(name:'profileSetsPage')
    page(name:'profileSetPage')
    page(name:'mappingPage')
    page(name:'buttonMapPage')
    page(name:'dialBehaviorPage')
    page(name:'removeSetPage')
    page(name:'createObjectPage')
    page(name:'copyDialPage')
    page(name:'maintenancePage')
    page(name:'defaultsPage')
    page(name:'duplicateObjectPage')
    page(name:'cancelObjectPage')
    page(name:'removeProfilePage')
    page(name:'resumeFixedPage')
}

def mainPage() {
    migrateDeviceSelections()
    dynamicPage(name:'mainPage',title:'Hue Tap Dial Controller · 0.5.24 beta',install:true,uninstall:true) {
        if (!state.ready || !state.key || state.authorizedHost != settings.bridgeHost?.trim()) {
            section('Connect your Hue Bridge') { bridgeInputs() }
        } else {
            section('Hue Bridge') {
                paragraph "Bridge: ${settings.bridgeHost} · ${bridgeDevice()?.currentValue('connectionStatus') ?: 'Not started'}"
                href(name:'bridgeSettings',page:'bridgePage',title:'Bridge settings and discovery',description:'Authorization, discover dials, reconnect and logging')
            }
        }
        section('Your Tap Dials') {
            if (!state.ready) paragraph 'Authorize and discover, then select Done. Reopen the controller to configure your dials.'
            else if (!(state.dials ?: [:])) paragraph 'No dials discovered. Open Bridge settings to refresh discovery.'
            else (state.dials ?: [:]).each { rid, entry ->
                href(name:"dial_${rid}",page:'dialPage',params:[rid:rid.toString()],title:entry.name.toString(),
                    description:"${profilesFor(rid.toString()).size()} enabled profiles · ${targetSlots(rid.toString()).size()} device sets · ${profileSetSlots(rid.toString()).size()} button layouts",state:'complete')
            }
        }
        if (state.ready) section('Controller settings') {
            href(name:'functionDefaults',page:'defaultsPage',title:'Function profile defaults',description:'Starting settings for new profiles')
            href(name:'maintenance',page:'maintenancePage',params:[scope:'all'],title:'Reset configuration',description:'Remove configuration while retaining Hue authorization')
        }
        section('App name') { label title:'Name this bridge instance',required:false }
    }
}
void bridgeInputs() {
    paragraph 'Pair your Tap Dial with Hue first. HTDC uses its own authorization, independently of CoCoHue.'
    input 'bridgeHost','text',title:'Hue Bridge IPv4 address',required:false,submitOnChange:true
    input 'authorize','button',title:'Authorize (press physical Hue link button first)'
    paragraph(state.notice ?: 'Not yet authorized.')
    if (state.key && state.authorizedHost == settings.bridgeHost?.trim()) {
        input 'discover','button',title:'Discover / refresh rotary devices'
        paragraph "Discovered rotary devices: ${(state.dials ?: [:]).size()}"
        if (state.excludedDials) input 'restoreDials','button',title:'Rediscover removed Tap Dials',submitOnChange:true
        input 'enabled','bool',title:'Enable event listener',defaultValue:true,submitOnChange:true
        input 'debugLogging','bool',title:'Log incoming rotary and button reports and processing times',defaultValue:false,submitOnChange:true
        paragraph "Event stream: ${bridgeDevice()?.currentValue('connectionStatus') ?: 'Save this app to start'}"
        input 'reconnect','button',title:'Reconnect event stream'
    }
}
def bridgePage() {
    dynamicPage(name:'bridgePage',title:'Bridge settings',nextPage:'mainPage') {
        section('Connection') { bridgeInputs() }
        section { href(name:'bridgeBack',page:'mainPage',title:'Back to controller') }
    }
}
Map pageContext(String page,params=null) {
    Map routes=state.editorRoutes ?: [:]
    Map route=routes[page] ?: [:]
    if (params instanceof Map && params) {
        // A new explicit href replaces, rather than merges, the old route.
        if (params.containsKey('rid') || params.containsKey('scope')) {
            Map incoming=params.collectEntries { k,v -> [(k.toString()):v?.toString()] }
            if (page=='duplicateObjectPage' && incoming!=route && incoming.rid && incoming.kind) {
                clearCreationResults(incoming.rid,['duplicate:'+incoming.kind])
                clearDuplicateDraft(incoming.rid,incoming.kind)
            }
            route=params.collectEntries { k,v -> [(k.toString()):v?.toString()] }
            routes[page]=route;state.editorRoutes=routes
        }
    }
    if (route.rid && (state.dials ?: [:]).containsKey(route.rid)) {
        state.editorDial=route.rid
        if (page!='dialPage') { routes.dialPage=[rid:route.rid];state.editorRoutes=routes }
    }
    route
}
String uiRid(params) {
    String rid=params?.rid?.toString() ?: state.editorDial?.toString()
    (state.dials ?: [:]).containsKey(rid) ? rid : null
}
String controllerAppId() { app.id.toString() }
String editorList(String kind) { kind=='target'?'deviceSetsPage':kind=='profile'?'profileSetsPage':'functionsPage' }
String objectLabel(String kind) { kind=='target'?'device set':kind=='profile'?'button layout':'function profile' }
void rememberListContext(String rid,String page) {
    pageContext(page,[rid:rid])
}
String dialName(String rid) { (state.dials ?: [:])[rid]?.name?.toString() ?: 'Tap Dial' }
void backToDial(String rid) {
    href(name:'backDial',page:'dialPage',params:[rid:rid],title:"Back to ${dialName(rid)}")

}
def invalidEditor(String pageName) {
    dynamicPage(name:pageName,title:'Configuration not available',nextPage:'mainPage') {
        section { paragraph 'This item is no longer available.'; if (uiRid(null)) backToDial(uiRid(null)); else href(name:'back',page:'mainPage',title:'Back to controller') }
    }
}
String htmlText(value) {
    (value == null ? '' : value.toString()).replace('&','&amp;').replace('<','&lt;').replace('>','&gt;').replace('"','&quot;').replace("'","&#39;")
}
String gestureTitle(String gesture) { gestureOptions()[gesture] ?: gesture }
String gestureSummary(Integer button,String gesture) { button>0 ? "Button ${button} · ${gestureTitle(gesture)}".toString() : 'No button shortcut' }
String tableHtml(List headers,List rows) {
    String style='border-collapse:collapse;width:100%;font-size:0.93em;table-layout:fixed'
    String cell='padding:8px 5px;border:1px solid #929ba2;vertical-align:top;overflow-wrap:anywhere'
    String head=headers.collect { "<th style='${cell};background:#234457;color:#fff;text-align:left'>${htmlText(it)}</th>" }.join('')
    String content=rows.collect { row ->
        '<tr>'+row.collect { value -> "<td style='${cell}'>${htmlText(value).replace('\n','<br>')}</td>" }.join('')+'</tr>'
    }.join('')
    "<table style='${style}'><thead><tr>${head}</tr></thead><tbody>${content}</tbody></table>"
}
String setLabel(String rid,String kind,String slot) { kind=='target' ? targetLabel(rid,slot) : profileSetLabel(rid,slot) }
String profileNameFor(String rid,String id) {
    def pr=allProfilesFor(rid).find { it.id.toString()==id }
    pr ? (pr.profileName().toString()+(pr.profileEnabled()?'':' (not enabled)')) : "Unavailable profile #${id}".toString()
}
void dialWorkspace(String rid) {
    section('1. Define the controls') {
        href(name:'deviceSets',page:'deviceSetsPage',params:[rid:rid],title:'Device sets',description:"${targetSlots(rid).size()} sets · define devices for fixed and dynamic device profiles")
        href(name:'functions',page:'functionsPage',params:[rid:rid],title:'Function profiles',description:"${profilesFor(rid).size()} enabled · rotary functions and settings")
    }
    section('2. Assign the buttons') {
        href(name:'layouts',page:'profileSetsPage',params:[rid:rid],title:'Button layouts',description:"Default buttons and ${profileSetSlots(rid).size()} additional presets · assign functions, device selection and layout changes here")
        href(name:'buttonMap',page:'buttonMapPage',params:[rid:rid],title:'Review button actions',description:'See what each interaction will do in the selected layout')
    }
    section('3. Optional settings') {
        href(name:'behavior',page:'dialBehaviorPage',params:[rid:rid],title:'Dial behavior and defaults',description:'Starting layout and double-tap timing')
    }
}
def dialPage(params=null) {
    params=pageContext('dialPage',params)
    String rid=uiRid(params)
    if (!rid) return invalidEditor('dialPage')
    dynamicPage(name:'dialPage',title:dialName(rid),nextPage:'mainPage') {
        section('Current selection') {
            paragraph tableHtml(['Button layout','Active function','Currently controlling','Selected dynamic device set'],[[
                profileSetLabel(rid,selectedProfileSet(rid)),
                rawDevice(rid)?.currentValue('activeFunction') ?: 'None',
                rawDevice(rid)?.currentValue('controlledDeviceSet') ?: 'None',
                targetOptions(rid)[selectedTarget(rid)] ?: 'None'
            ]])
        }
        if (!allProfilesFor(rid) && !targetSlots(rid) && !profileSetSlots(rid)) {
            setupGuideContent(rid)
        } else {
            section('Start here') {
                href(name:'setupGuide',page:'setupPage',params:[rid:rid],title:'Setup guide or advanced setup',description:'Choose guided steps or open the complete configuration. You can mix and match all features at any time.')
            }
            dialWorkspace(rid)
        }
        section('Manage this dial') {
            href(name:'copyDial',page:'copyDialPage',params:[rid:rid],title:'Duplicate configuration to another Tap Dial')
            href(name:'deleteDial',page:'maintenancePage',params:[rid:rid],title:'Remove this Tap Dial')
        }
        section { href(name:'controller',page:'mainPage',title:'Back to controller') }
    }
}
String profileKindLabel(String kind) {
    [fixed:'Fixed device profile',dynamic:'Dynamic device profile',virtual:'Virtual profile'][kind] ?: 'Function profile'
}
List allProfilesFor(String rid) { (childApps ?: []).findAll { it.getDialId()==rid }.sort { it.id as Long } }
def functionsPage(params=null) {
    params=pageContext('functionsPage',params)
    String rid=uiRid(params)
    if (!rid) return invalidEditor('functionsPage')
    ['fixed','dynamic','virtual'].each { clearObjectDraft(rid,it) }
    clearCreationResults(rid,['duplicate:function']);clearDuplicateDraft(rid,'function')
    cleanupCancelledProfiles(rid)
    dynamicPage(name:'functionsPage',title:"${dialName(rid)} · Function profiles",nextPage:'dialPage') {
        section('Create function profiles') {
            paragraph 'A function profile is a combination of a function and its settings. You can create several Dimmer profiles, for example, with different sensitivity, range, acceleration or devices.'
            paragraph 'Choose the kind of profile below. You assign buttons separately after creating profiles.'
            if (state.profileNotice) paragraph state.profileNotice
        }
        [
            fixed:'Always controls its own named device set. Supports direct scene selection and universal device control.',
            dynamic:'Controls compatible devices in the selected dynamic device set. Supports universal device control, but not scene selection.',
            virtual:'Reports values and events for automations, without direct device control. Raw relative rotation and generic numeric value require a virtual profile. Scene selection can also be virtual.'
        ].each { kind, explanation ->
            section(profileKindLabel(kind)) {
                paragraph explanation
                List group=allProfilesFor(rid).findAll { it.profileKind()==kind }
                group.each { pr ->
                    href(name:"editProfile_${pr.id}",url:"/installedapp/configure/${pr.id}/mainPage",title:pr.profileName(),
                         description:"${pr.functionTypeLabel()} · ${pr.profileStateLabel()}",state:pr.profileEnabled()?'complete':null)
                }
                href(name:"newFunction_${kind}",page:'createObjectPage',params:[rid:rid,kind:kind],title:"Add ${profileKindLabel(kind).toLowerCase()}",description:'Begin profile configuration')
            }
        }
        section('Manage profiles') {
            if (allProfilesFor(rid).any { it.canDuplicate() })
                href(name:'duplicateProfiles',page:'duplicateObjectPage',params:[rid:rid,kind:'function'],title:'Duplicate a function profile')
            if (allProfilesFor(rid))
                href(name:'deleteProfiles',page:'removeProfilePage',params:[rid:rid],title:'Delete a function profile or unfinished draft')
            if (state.profileNotice) paragraph state.profileNotice
        }
        List unassigned=(childApps ?: []).findAll { !it.getDialId() }
        if (unassigned && rid==(state.dials ?: [:]).keySet().find { true }?.toString()) section('Unassigned drafts (from earlier versions)') {
            paragraph 'Open a draft and assign it to a dial, or remove it if it is no longer needed.'
            unassigned.each { pr -> href(name:"draft_${pr.id}",url:"/installedapp/configure/${pr.id}/mainPage",title:pr.profileName(),description:'Not assigned to a dial') }
        }
        section { backToDial(rid) }
    }
}
void addFunctionProfile(String rid,String kind) {
    if (!(state.dials ?: [:]).containsKey(rid) || !(kind in ['fixed','dynamic','virtual'])) return
    def child=null
    try {
        String base="New ${profileKindLabel(kind).toLowerCase()}".toString()
        String name=base
        List names=allProfilesFor(rid).collect { it.profileName().toLowerCase() }
        int n=2
        while (names.contains(name.toLowerCase())) { name="${base} ${n}".toString(); n++ }
        child=addChildApp('imdrewsf','Hue Tap Dial Function',name)
        if (!child) throw new IllegalStateException('Hub did not return a new child app')
        child.prepareNewProfile(rid,kind,name)
        state.profileNotice="Created ${name}. Open it in the ${profileKindLabel(kind)} list, choose its function and settings, then select Done."
    } catch (Exception ex) {
        state.profileNotice='Could not prepare the profile. '+(child?'An incomplete draft may exist. Open or remove it before retrying. ':'')+(ex.message ?: '')
        log.warn "HTDC profile creation failed: ${ex.message}"
    }
}

void setupGuideContent(String rid) {
    String key="setupStyle_${rid}"
    String style=settings[key]?.toString() ?: 'fixed'
    section('Choose a starting point') {
        input key,'enum',title:'Starting configuration',options:[
            fixed:'Control specific devices or trigger automations',
            dynamic:'Reuse the same functions across different devices or rooms',
            sets:'Change button layouts when switching devices',
            advanced:'Advanced setup (show all configuration)'
        ],defaultValue:'fixed',required:false,submitOnChange:true
        paragraph 'Your choice only changes this guide. It does not configure the dial, limit its features or lock you into a setup type. You can mix fixed device, dynamic device and virtual profiles, device sets and button layouts on the same dial at any time.'
    }
    if (style=='advanced') dialWorkspace(rid)
    else section('Follow these steps') {
        int step=1
        href(name:'stepDevices',page:'deviceSetsPage',params:[rid:rid],title:"${step++}. Define device sets",description:'Create one reusable set per device or group. Fixed and dynamic device profiles both use these sets. Skip this step for virtual profiles only.')
        href(name:'stepFunctions',page:'functionsPage',params:[rid:rid],title:"${step++}. Create function profiles",description:style=='fixed'?'Create fixed device profiles for specific devices, or virtual profiles for automations.':'Create dynamic device profiles to reuse across device sets. Add fixed device or virtual profiles wherever useful.')

        if (style=='sets') {
            href(name:'stepSets',page:'profileSetsPage',params:[rid:rid],title:"${step++}. Create button layouts",description:'Create named presets for lighting, music or other uses. Assign functions, device changes and layout changes to button interactions.')
            href(name:'stepMain',page:'profileSetPage',params:[rid:rid,slot:'__global__'],title:"${step++}. Assign navigation in the Default buttons",description:'Choose actions for selecting devices and layouts. Other layouts can reuse these actions or replace them.')
        } else {
            href(name:'stepMain',page:'profileSetPage',params:[rid:rid,slot:'__global__'],title:"${step++}. Assign buttons in the Default buttons",description:style=='fixed'?'Choose which function each button interaction selects.':'Assign some interactions to select a device set and others to select dynamic or fixed device profiles.')
        }
        href(name:'stepBehavior',page:'dialBehaviorPage',params:[rid:rid],title:"${step++}. Starting layout (optional)",description:'Choose the starting layout in Dial behavior. Set defaults, retention and inactivity actions inside each layout.')
        href(name:'stepReview',page:'buttonMapPage',params:[rid:rid],title:"${step++}. Review button actions",description:'Preview each layout to confirm what each button interaction does.')
        paragraph 'Return to the controller main page and select Done to apply the configuration.'
    }
}
def setupPage(params=null) {
    params=pageContext('setupPage',params)
    String rid=uiRid(params)
    if (!rid) return invalidEditor('setupPage')
    dynamicPage(name:'setupPage',title:"${dialName(rid)} · Setup guide",nextPage:'dialPage') {
        setupGuideContent(rid)
        section { backToDial(rid) }
    }
}
String standardKey(String rid,String interaction,Integer button) { "standardCell_${rid}_${interaction}_${button}".toString() }
List standardProfileIds(String rid,String interaction,Integer button) {
    def saved=settings[standardKey(rid,interaction,button)]
    // Explicit '0' means no standard function. A missing setting retains the
    // old per-profile assignment, even for a paused profile.
    List ids=saved instanceof Collection ? saved.collect { it.toString() } : (saved ? [saved.toString()] : [])
    if (ids) return ids.findAll { it!='0' }.unique()
    allProfilesFor(rid).findAll { it.selectionButton()==button && it.selectionGesture()==interaction }.collect { it.id.toString() }
}
String standardCellText(String rid,String interaction,Integer button) {
    List ids=standardProfileIds(rid,interaction,button)
    ids ? ids.collect { profileNameFor(rid,it) }.join(' / ') : 'No function'
}

def deviceSetsPage(params=null) {
    params=pageContext('deviceSetsPage',params)
    String rid=uiRid(params)
    if (!rid) return invalidEditor('deviceSetsPage')
    clearObjectDraft(rid,'target');clearCreationResults(rid,['duplicate:target']);clearDuplicateDraft(rid,'target')
    dynamicPage(name:'deviceSetsPage',title:"${dialName(rid)} · Device sets",nextPage:'dialPage') {
        section('Device sets') {
            paragraph 'Define one reusable device or group and its synchronization reference. Device sets do not select functions or layouts.'
            if (targetSlots(rid).any { requiresLegacyMembership(rid,it) }) paragraph 'Open any device set needing review to confirm its previous member devices.'
            targetSlots(rid).each { slot ->
                List devices=slotDevices(rid,slot)
                href(name:"target_${slot}",page:'deviceSetPage',params:[rid:rid,slot:slot],title:targetLabel(rid,slot),
                    description:"${devices.size()} devices"+(requiresLegacyMembership(rid,slot)?' · Review membership':''),state:devices && !requiresLegacyMembership(rid,slot) ? 'complete' : null)
            }
            if (targetSlots(rid).size()<16) href(name:'newTarget',page:'createObjectPage',params:[rid:rid,kind:'target'],title:'Add device set')
            else paragraph '16 device sets are configured.'
            if (targetSlots(rid) && targetSlots(rid).size()<16) href(name:'duplicateTargetList',page:'duplicateObjectPage',params:[rid:rid,kind:'target'],title:'Duplicate a device set')
            if (state.configNotice) paragraph state.configNotice
        }
        section { backToDial(rid) }
    }
}
def deviceSetPage(params=null) {
    params=pageContext('deviceSetPage',params)
    String rid=uiRid(params); String slot=params?.slot?.toString()
    if (!rid || !targetSlots(rid).contains(slot)) return invalidEditor('deviceSetPage')
    rememberListContext(rid,'deviceSetsPage')
    clearCreationResults(rid,['duplicate:target'])
    String k="${rid}_${slot}"
    dynamicPage(name:'deviceSetPage',title:"${dialName(rid)} · ${targetLabel(rid,slot)}",nextPage:'deviceSetsPage') {
        section('Devices') {
            input "targetName_${k}",'text',title:'Device set name',required:false,submitOnChange:true
            migrateDeviceSelections()
            deviceMembershipInput(nativeSetKey(rid,slot))
            if (requiresLegacyMembership(rid,slot)) {
                List previous=slotDevices(rid,slot)
                paragraph "The previous device selection could not be transferred automatically. Previous available members: ${previous.collect { it.displayName ?: it.id }.join(', ') ?: 'None'}. Select the intended members above, then confirm. The previous selection remains in effect until you confirm."
                input "confirmSetMembers_${rid}_${slot}".toString(),'button',title:'Use selected member devices',submitOnChange:true
            }
            List devices=slotDevices(rid,slot)
            if (devices) {
                Map refs=['__auto__':'Automatic (first compatible device)']
                devices.each { t -> refs[t.id.toString()]=t.displayName }
                String refKey=targetReferenceSettingKey(rid,slot)
                String oldRef=(settings[refKey] ?: (state.deviceReferenceDefaults ?: [:])[refKey])?.toString()
                if (oldRef && !refs.containsKey(oldRef)) refs[oldRef]='Unavailable reference (automatic fallback)'
                input targetReferenceSettingKey(rid,slot),'enum',title:'Synchronization reference',options:refs,defaultValue:targetReferenceId(rid,slot) ?: '__auto__',required:false,submitOnChange:true

            } else paragraph 'Choose at least one device before this set can be selected.'
        }
        section('Manage device set') {
            href(name:'duplicateTarget',page:'duplicateObjectPage',params:[rid:rid,kind:'target',source:slot],title:'Duplicate this device set')
            href(name:'removeTarget',page:'removeSetPage',params:[rid:rid,slot:slot,kind:'target'],title:'Remove this device set')
        }
        section { href(name:'backTargets',page:'deviceSetsPage',params:[rid:rid],title:'Back to Device sets') }
    }
}
def profileSetsPage(params=null) {
    params=pageContext('profileSetsPage',params)
    String rid=uiRid(params)
    if (!rid) return invalidEditor('profileSetsPage')
    clearObjectDraft(rid,'profile');clearCreationResults(rid,['duplicate:profile']);clearDuplicateDraft(rid,'profile')
    dynamicPage(name:'profileSetsPage',title:"${dialName(rid)} · Button layouts",nextPage:'dialPage') {
        section('Default buttons') {
            paragraph 'Start here. A button layout defines button actions, default devices and functions, retention and inactivity behavior. Each interaction can select a function, devices, a layout or a combination. All layouts use the same function profiles.'
            href(name:'mainLayout',page:'profileSetPage',params:[rid:rid,slot:'__global__'],title:'Default buttons',description:'Normal starting layout. Assign your usual actions here.')
        }
        section('Additional layout presets (optional)') {
            paragraph 'Use presets to change the button actions when switching between lighting, speakers, blinds or other uses. A preset can keep or replace individual actions from the Default buttons. You do not need additional layouts just to switch devices.'
            profileSetSlots(rid).each { slot ->
                String target=layoutTarget(rid,slot)
                String requested=settings["layoutTarget_${rid}_${slot}".toString()]?.toString()
                String detail=target ? (layoutDeviceLocked(rid,slot)?"Locked to ${targetLabel(rid,target)}":"Selects ${targetLabel(rid,target)} when loaded directly").toString() : ((requested && requested!='__keep__') ? 'Assigned device set unavailable' : 'Keeps current devices when loaded directly')
                href(name:"set_${slot}",page:'profileSetPage',params:[rid:rid,slot:slot],title:profileSetLabel(rid,slot),
                    description:detail)
            }
            if (profileSetSlots(rid).size()<16) href(name:'newLayout',page:'createObjectPage',params:[rid:rid,kind:'profile'],title:'Add button layout')
            else paragraph '16 additional layouts are configured.'
            if (profileSetSlots(rid).size()<16) href(name:'duplicateLayoutList',page:'duplicateObjectPage',params:[rid:rid,kind:'profile'],title:'Duplicate a button layout')
            if (state.configNotice) paragraph state.configNotice
        }
        section { backToDial(rid) }
    }
}
String matrixKey(String rid,String slot,String gesture,Integer button) { "profileSetCell_${rid}_${slot}_${gesture}_${button}".toString() }
String unassignedSetAction(String rid,String slot) {
    if (slot=='__global__' || !profileSetSlots(rid).contains(slot)) return '0'
    List fresh=state.newIsolatedProfileSets ?: []
    fresh.contains("${rid}:${slot}".toString()) ? '__none__' : '0'
}
String configuredCellChoice(String rid,String slot,String gesture,Integer button) {
    String explicit=settings[matrixKey(rid,slot,gesture,button)]?.toString()
    if (explicit) return explicit
    profileSetMappings(rid,slot).find { it.gesture==gesture && it.button==button }?.profile ?: unassignedSetAction(rid,slot)
}
String cellProfile(String rid,String slot,String gesture,Integer button) {
    if (slot=='__global__' || !profileSetSlots(rid).contains(slot)) return '0'
    configuredCellChoice(rid,slot,gesture,button)
}
List uiGestures() { ['push','held','double','initial','released'] }
// A new action belongs to the layout that is active BEFORE the interaction.
// Untouched legacy cells retain their old behavior; an explicit action replaces
// the old device shortcut, layout shortcut and function mapping for that cell.
String layoutActionKey(String rid,String slot,String interaction,Integer button) {
    "layoutAction_${rid}_${slot}_${interaction}_${button}".toString()
}
String layoutCompatibleKey(String rid,String slot,String interaction,Integer button) {
    "layoutCompatible_${rid}_${slot}_${interaction}_${button}".toString()
}
List layoutCompatibleIds(String rid,String slot,String interaction,Integer button) {
    def value=settings[layoutCompatibleKey(rid,slot,interaction,button)]
    (value instanceof Collection ? value : (value ? [value] : [])).collect { it.toString() }.unique()
}
boolean validLayout(String rid,String slot) { slot=='__global__' || profileSetSlots(rid).contains(slot) }
boolean newLayout(String rid,String slot) { (state.buttonLayoutPresets ?: []).contains("${rid}:${slot}".toString()) }
String layoutAction(String rid,String slot,String interaction,Integer button) {
    String saved=settings[layoutActionKey(rid,slot,interaction,button)]?.toString()
    String category=settings[actionTypeKey(rid,slot,interaction,button)]?.toString()
    if (category || saved) return resolvedSelection(category ?: selectionType(saved),saved,actionDestinationStem(rid,slot,interaction,button))
    if (slot=='__global__') return hasLegacyButtonAction(rid,slot,interaction,button) ? '__legacy__' : '__none__'
    if (newLayout(rid,slot)) return '__main__'
    hasLegacyButtonAction(rid,slot,interaction,button) ? '__legacy__' : '__main__'
}
boolean layoutDeviceLocked(String rid,String slot) { def target=settings["layoutTarget_${rid}_${slot}".toString()];target && target!='__keep__' && settings["layoutLockDevice_${rid}_${slot}".toString()]==true }
String layoutTarget(String rid,String slot) {
    if (!validLayout(rid,slot)) return null
    String target=settings["layoutTarget_${rid}_${slot}".toString()]?.toString()
    target && slotDevices(rid,target) ? target : null
}
// Store the editor's action type separately from its destination. Older
// encoded assignments remain readable until explicitly edited. Runtime and
// copy/preview paths continue to use the original canonical action format.
String actionTypeKey(String rid,String slot,String interaction,Integer button) {
    "actionType_${rid}_${slot}_${interaction}_${button}".toString()
}
String actionDestinationStem(String rid,String slot,String interaction,Integer button) {
    "actionDestination_${rid}_${slot}_${interaction}_${button}".toString()
}
String idleTypeKey(String rid,String slot) { "idleActionType_${rid}_${slot}".toString() }
String idleDestinationStem(String rid,String slot) { "idleDestination_${rid}_${slot}".toString() }
Map selectionPrefixes() { ['__function__':'function:','__device__':'device:','__layout__':'layout:','__temporary__':'temporary:'] }
String selectionType(String encoded) {
    if (!encoded) return '__none__'
    def match=selectionPrefixes().find { kind,prefix -> encoded.startsWith(prefix) }
    match ? match.key.toString() : encoded
}
String selectionDestinationKey(String stem,String kind) { (stem+'_'+kind).toString() }
String selectionDestination(String kind,String encoded,String stem) {
    String prefix=selectionPrefixes()[kind]
    if (!prefix) return null
    def value=settings[selectionDestinationKey(stem,kind)]
    if (value!=null) return value.toString()=='__unset__' ? null : value.toString()
    encoded?.startsWith(prefix) ? encoded.substring(prefix.length()) : null
}
String resolvedSelection(String kind,String encoded,String stem) {
    String prefix=selectionPrefixes()[kind]
    if (!prefix) return kind
    String dest=selectionDestination(kind,encoded,stem)
    dest ? prefix+dest : kind
}
Map selectionTypeOptions(boolean idle=false) {
    Map choices=['__function__':'Select function profile','__device__':'Select device set',
        '__layout__':'Load button layout','__pair__':'Select device set AND load button layout']
    if (!idle) {
        choices['__temporary__']='Temporarily load button layout'
        choices['__temporaryPair__']='Select device set AND temporarily load button layout'
    }
    choices['__compatible__']='Select function based on device compatibility (advanced)'
    choices['__clear__']='Clear active function (lock rotary)'
    if (idle) choices['__previous__']='Return to previous button layout'
    choices['__none__']=idle?'No action (timer disabled)':'No action'
    choices
}
Map layoutActionOptions(String rid,String slot,String interaction,Integer button) {
    Map choices=selectionTypeOptions(false)
    if (slot!='__global__') choices['__main__']='Unconfigured (inherit Default buttons)'
    if (layoutAction(rid,slot,interaction,button)=='__legacy__' || legacyButtonCell(rid,slot,interaction,button)!='—') choices['__legacy__']='Keep previous assignment (existing setup)'
    choices
}
Map destinationChoices(String rid,String kind,String slot) {
    if (kind=='__function__') return profilesFor(rid).collectEntries { pr -> [(pr.id.toString()):profileOption(pr)] }
    if (kind=='__device__') return targetOptions(rid)
    if (kind=='__temporary__') return profileSetOptions(rid).findAll { id,name -> id!=slot }
    if (kind=='__layout__') return profileSetOptions(rid)
    [:]
}
void selectionDestinationInput(String rid,String slot,String kind,String encoded,String stem) {
    if (!selectionPrefixes().containsKey(kind)) return
    Map choices=['__unset__':'Choose…']+destinationChoices(rid,kind,slot)
    String selected=selectionDestination(kind,encoded,stem)
    if (selected && !choices.containsKey(selected)) choices[selected]='Unavailable selection (no action)'
    String title=kind=='__function__'?'Function profile':kind=='__device__'?'Device set':'Button layout to load'
    input selectionDestinationKey(stem,kind),'enum',title:title,options:choices,defaultValue:selected ?: '__unset__',required:false,submitOnChange:true
    if (!destinationChoices(rid,kind,slot)) paragraph "No available ${title.toLowerCase()}. Create one first."
    else if (!selected) paragraph 'Choose a destination to complete this action. Until then, it will do nothing.'
}
Integer temporarySeconds(String rid,String slot,String interaction,Integer button) {
    Math.max(1,Math.min(86400,(settings["temporarySeconds_${rid}_${slot}_${interaction}_${button}".toString()] ?: 15) as Integer))
}
String pairTargetKey(String rid,String slot,String interaction,Integer button) { "pairTarget_${rid}_${slot}_${interaction}_${button}".toString() }
String pairLayoutKey(String rid,String slot,String interaction,Integer button) { "pairLayout_${rid}_${slot}_${interaction}_${button}".toString() }
String pairTarget(String rid,String slot,String interaction,Integer button) { settings[pairTargetKey(rid,slot,interaction,button)]?.toString() }
String pairLayout(String rid,String slot,String interaction,Integer button) { settings[pairLayoutKey(rid,slot,interaction,button)]?.toString() }
boolean validPair(String rid,String target,String layout) { targetOptions(rid).containsKey(target) && validLayout(rid,layout) && (!layoutDeviceLocked(rid,layout) || layoutTarget(rid,layout)==target) }
String layoutActionText(String rid,String slot,String interaction,Integer button,boolean inherited=false) {
    String choice=layoutAction(rid,slot,interaction,button)
    if (choice=='__main__') {
        if (slot=='__global__' || inherited) return 'Invalid Default buttons inheritance'
        return "Inherited: ${layoutActionText(rid,'__global__',interaction,button,true)}".toString()
    }
    if (choice=='__legacy__') {
        String old=legacyButtonCell(rid,slot,interaction,button)
        return old=='—' ? 'Previous: no action' : "Previous: ${old}".toString()
    }
    if (choice=='__none__') return 'No action'
    if (choice=='__clear__') return 'Clear active function (lock rotary)'
    if (selectionPrefixes().containsKey(choice)) return 'Incomplete: '+selectionTypeOptions(false)[choice]+' (choose a destination)'
    if (choice in ['__pair__','__temporaryPair__']) {
        String target=pairTarget(rid,slot,interaction,button); String dest=pairLayout(rid,slot,interaction,button)
        return validPair(rid,target,dest) ? "Devices: ${targetLabel(rid,target)} + layout: ${profileSetLabel(rid,dest)}${choice=='__temporaryPair__'?' (temporary)':''}".toString() : 'Select devices and layout (incomplete or unavailable)'
    }
    if (choice=='__compatible__') {
        List ids=layoutCompatibleIds(rid,slot,interaction,button)
        return ids ? "First compatible: ${ids.collect { profileNameFor(rid,it) }.join(' / ')}".toString() : 'No compatible functions selected'
    }
    if (choice.startsWith('function:')) return "Function: ${profileNameFor(rid,choice.substring(9))}".toString()
    if (choice.startsWith('device:')) {
        String target=choice.substring(7)
        if (!targetOptions(rid).containsKey(target)) return 'Unavailable device set'
        return "Devices: ${targetLabel(rid,target)}"
    }
    if (choice.startsWith('temporary:')) return "Temporary: ${profileSetLabel(rid,choice.substring(10))} (${temporarySeconds(rid,slot,interaction,button)}s idle)".toString()
    if (choice.startsWith('layout:')) {
        String dest=choice.substring(7)
        if (!validLayout(rid,dest)) return 'Unavailable layout'
        String target=layoutTarget(rid,dest)
        String requested=settings["layoutTarget_${rid}_${dest}".toString()]?.toString()
        if (requested && requested!='__keep__' && !target) return "Layout: ${profileSetLabel(rid,dest)} (default device set unavailable)".toString()
        return "Layout: ${profileSetLabel(rid,dest)}"+(target?" + devices: ${targetLabel(rid,target)}":'')
    }
    'Unavailable action'
}
String setMatrix(String rid,String slot) {
    tableHtml(['Interaction','Button 1','Button 2','Button 3','Button 4'],uiGestures().collect { g ->
        [gestureTitle(g)]+(1..4).collect { n -> layoutActionText(rid,slot,g,n) }
    })
}
def profileSetPage(params=null) {
    params=pageContext('profileSetPage',params)
    String rid=uiRid(params); String slot=params?.slot?.toString()
    if (!rid || !validLayout(rid,slot)) return invalidEditor('profileSetPage')
    rememberListContext(rid,'profileSetsPage')
    clearCreationResults(rid,['duplicate:profile'])
    String k="${rid}_${slot}"
    boolean main=slot=='__global__'
    dynamicPage(name:'profileSetPage',title:"${dialName(rid)} · ${profileSetLabel(rid,slot)}",nextPage:'profileSetsPage') {
        section { href(name:'backSetsTop',page:'profileSetsPage',params:[rid:rid],title:'Back to Button layouts') }
        if (!main) section('Layout name') { input "profileSetName_${k}",'text',title:'Button layout name',required:false,submitOnChange:true }
        section('Button actions') {
            paragraph(main ? 'Assign the interactions used by unconfigured buttons in other layouts.' : 'Unconfigured interactions inherit Default buttons. No action explicitly blocks inheritance.')
            paragraph setMatrix(rid,slot)

            if (uiGestures().any { g -> (1..4).any { n -> layoutAction(rid,slot,g,n)=='__legacy__' } }) paragraph 'Previous assignments are shown here. Replace a Previous action to choose a specific action for this interaction.'
            uiGestures().each { interaction ->
                href(name:"edit_${interaction}",page:'mappingPage',params:[rid:rid,slot:slot,gesture:interaction],title:"Edit ${gestureTitle(interaction)}",description:'Choose the action for each of the four buttons')
            }
        }
        section('Button controller for automations') {
            input "layoutButtonDevice_${k}",'bool',title:'Create virtual button controller for this layout',defaultValue:false,required:false,submitOnChange:true
            paragraph 'While this layout is active, its virtual button controller reports every recognized button interaction, including inherited and unassigned actions. Its layoutStatus changes when loaded or unloaded. Turn this option off to remove the device (rules using it may need revision).'
        }
        section('Device set on layout load') {
            Map choices=['__keep__':'Keep current device set']+targetOptions(rid)
            String saved=settings["layoutTarget_${k}".toString()]?.toString()
            if (saved && !choices.containsKey(saved)) choices[saved]='Unavailable device set (blocks direct layout selection)'
            input "layoutTarget_${k}",'enum',title:'When loaded directly, select',options:choices,defaultValue:'__keep__',required:false,submitOnChange:true
            if (layoutTarget(rid,slot)) input "layoutLockDevice_${k}".toString(),'bool',title:'Lock this layout to this device set',defaultValue:false,required:false,submitOnChange:true
            paragraph 'A locked layout selects its device set on load, even without a function. Device-only actions cannot change it. Leaving the layout releases the lock. Fixed profiles can still control their own sets.'
        }
        section('Function selection and retention') {
            Map defaults=['__none__':'None (require function selection)']
            profilesFor(rid).findAll { !layoutTarget(rid,slot) || compatibleWithSet(it,layoutTarget(rid,slot)) }.each { pr -> defaults[pr.id.toString()]=profileOption(pr) }
            String saved=settings["layoutLoadFunction_${k}".toString()]?.toString()
            if (saved && !defaults.containsKey(saved)) defaults[saved]="Unavailable profile #${saved}"
            input "layoutLoadFunction_${k}",'enum',title:'Activate this function when loading the layout',options:defaults,defaultValue:'__none__',required:false,submitOnChange:true
            input "retainDevice_${k}",'bool',title:'Retain compatible function when devices change',defaultValue:false,submitOnChange:true
            input "retainLayout_${k}",'bool',title:'Retain function at the same button interaction',defaultValue:false,submitOnChange:true
            paragraph 'The starting function does not need a button assignment. A compatible retained function takes precedence when retention is enabled. Otherwise the starting function takes over. If neither is available, the dial waits.'
        }
        section('Inactivity action') {
            Map choices=timeoutOptions(rid)
            String action=layoutIdleAction(rid,slot)
            String category=selectionType(action)
            if (!choices.containsKey(category)) choices[category]='Unavailable action (no action)'
            input idleTypeKey(rid,slot),'enum',title:'After rotary inactivity',options:choices,defaultValue:category,required:false,submitOnChange:true
            selectionDestinationInput(rid,slot,category,settings["layoutIdleAction_${k}".toString()]?.toString(),idleDestinationStem(rid,slot))
            if (category!='__none__') input "layoutIdleSeconds_${k}",'number',title:'Inactivity timeout (seconds)',range:'1..86400',defaultValue:15,required:false,submitOnChange:true
            if (action=='__compatible__') input "idleCompatible_${k}",'enum',title:'Candidate functions (earliest created compatible profile wins)',options:profilesFor(rid).collectEntries { [(it.id.toString()):profileOption(it)] },multiple:true,required:false,submitOnChange:true
            if (action=='__pair__') {
                input "idleTarget_${k}",'enum',title:'Device set to select',options:['__unset__':'Choose…']+targetOptions(rid),required:false,submitOnChange:true
                input "idleLayout_${k}",'enum',title:'Button layout to load',options:['__unset__':'Choose…']+profileSetOptions(rid),required:false,submitOnChange:true
            }
            paragraph 'The action runs once after inactivity. A temporary activation overrides this timer for that visit.'
        }
        section {
            href(name:'backSets',page:'profileSetsPage',params:[rid:rid],title:'Back to Button layouts')
            href(name:'copyLayout',page:'duplicateObjectPage',params:[rid:rid,kind:'profile',source:slot],title:'Duplicate this button layout')
            if (!main) href(name:'removeProfileSet',page:'removeSetPage',params:[rid:rid,slot:slot,kind:'profile'],title:'Remove this button layout')
            else href(name:'clearDefaultButtons',page:'removeSetPage',params:[rid:rid,slot:'__global__',kind:'profile'],title:'Clear Default buttons')
        }
    }
}
// Describe the configuration without modifying the dial. Each event is
// resolved in the layout active at that point in the physical button sequence.
Map actionPreview(String rid,String slot,String interaction,Integer button) {
    String source=slot
    String action=layoutAction(rid,source,interaction,button)
    if (action=='__main__' && source!='__global__') {
        source='__global__'; action=layoutAction(rid,source,interaction,button)
    }
    String next=slot
    boolean assigned=false
    if (action=='__legacy__') {
        String legacy=legacyButtonCell(rid,source,interaction,button)
        assigned=legacy!='—'
        List targets=targetSlots(rid).findAll { targetButton(rid,it)==button && targetGesture(rid,it)==interaction && slotDevices(rid,it) }
        List sets=profileSetSlots(rid).findAll { profileSetButton(rid,it)==button && profileSetGesture(rid,it)==interaction }
        String linked=targets ? targetProfileSet(rid,targets[0].toString()) : null
        next=sets ? sets[0].toString() : (linked ?: slot)
    } else if (action in ['__pair__','__temporaryPair__']) {
        String target=pairTarget(rid,source,interaction,button); String dest=pairLayout(rid,source,interaction,button)
        assigned=validPair(rid,target,dest)
        if (action=='__temporaryPair__' && dest==slot) assigned=false
        if (assigned) next=dest
    } else if (action.startsWith('device:')) {
        String target=action.substring(7)
        assigned=targetOptions(rid).containsKey(target)
        if (assigned) next=targetProfileSet(rid,target) ?: slot
    } else if (action.startsWith('temporary:')) {
        String dest=action.substring(10); assigned=validLayout(rid,dest) && dest!=slot; if (assigned) next=dest
    } else if (action.startsWith('layout:')) {
        String dest=action.substring(7)
        String requested=settings["layoutTarget_${rid}_${dest}".toString()]?.toString()
        assigned=validLayout(rid,dest)
        if (assigned) next=dest
    } else if (action.startsWith('function:')) {
        assigned=profilesFor(rid).any { it.id.toString()==action.substring(9) }
    } else if (action=='__clear__') {
        assigned=true
    } else if (action=='__compatible__') {
        assigned=profilesFor(rid).any { layoutCompatibleIds(rid,source,interaction,button).contains(it.id.toString()) }
    }
    [assigned:assigned,next:next,action:action,text:layoutActionText(rid,slot,interaction,button)]
}
String mappingStatus(String rid,String slot,String interaction,Integer button) {
    String choice=layoutAction(rid,slot,interaction,button)
    Map preview=actionPreview(rid,slot,interaction,button)
    String prefix=choice=='__main__'?'Inherited from Default buttons':choice=='__legacy__'?'Previous assignment':choice=='__none__'?'Explicit no action':'Assigned in this layout'
    if (!preview.assigned) prefix=choice=='__none__'?'No action':choice=='__main__'?'Inherited (no available action)':choice=='__legacy__'?'Previous (no available action)':'Unavailable action'
    String msg="${prefix}: ${preview.text}".toString()
    if (preview.next!=slot) {
        Map dest=actionPreview(rid,preview.next.toString(),interaction,button)
        msg+="\nLoads ${profileSetLabel(rid,preview.next.toString())}."
        msg+=' The destination mapping is not run for this interaction.'
        if (choice!='__legacy__' && preview.action!='__legacy__' && dest.assigned) msg+=" Next time in that layout: ${dest.text} (not a conflict)."
        
    }
    msg
}
List timingWarnings(String rid,String slot,Integer button) {
    Map sequences=['Single push':['initial','released','push'],'Hold':['initial','held','released'],'Double tap':['initial','released','initial','released','double']]
    List warnings=[]
    sequences.each { label,events ->
        String current=slot
        List actions=[]
        events.each { interaction ->
            Map a=actionPreview(rid,current,interaction,button)
            if (a.assigned) actions << "${gestureTitle(interaction)} in ${profileSetLabel(rid,current)}: ${a.text}".toString()
            current=a.next.toString()
        }
        if (actions.size()>1) warnings << "${label}: ${actions.join(' → ')}".toString()
    }
    warnings
}
String assignmentReview(String rid,String slot,Integer button) {
    List warnings=timingWarnings(rid,slot,button)
    warnings ? 'Possible timing overlap (separate events from one physical interaction):\n'+warnings.join('\n') : 'No overlapping configured actions found in the usual press, hold and double-tap sequences.'
}
def mappingPage(params=null) {
    params=pageContext('mappingPage',params)
    String rid=uiRid(params); String slot=params?.slot?.toString(); String interaction=params?.gesture?.toString()
    if (!rid || !validLayout(rid,slot) || !uiGestures().contains(interaction)) return invalidEditor('mappingPage')
    pageContext('profileSetPage',[rid:rid,slot:slot])
    rememberListContext(rid,'profileSetsPage')
    dynamicPage(name:'mappingPage',title:"${profileSetLabel(rid,slot)} · ${gestureTitle(interaction)}",nextPage:'profileSetPage') {
        section { href(name:'backSetTop',page:'profileSetPage',params:[rid:rid,slot:slot],title:"Back to ${profileSetLabel(rid,slot)}") }
        (1..4).each { n ->
            section("Button ${n}") {
                String effective=layoutAction(rid,slot,interaction,n)
                String category=selectionType(effective)
                Map choices=layoutActionOptions(rid,slot,interaction,n)
                if (!choices.containsKey(category)) choices[category]='Unavailable saved action (no action)'
                paragraph "Current assignment: ${mappingStatus(rid,slot,interaction,n)}"
                input actionTypeKey(rid,slot,interaction,n),'enum',title:'Action',options:choices,defaultValue:category,required:false,submitOnChange:true
                selectionDestinationInput(rid,slot,category,settings[layoutActionKey(rid,slot,interaction,n)]?.toString(),actionDestinationStem(rid,slot,interaction,n))
                if (timingWarnings(rid,slot,n)) paragraph assignmentReview(rid,slot,n)
                if (effective in ['__pair__','__temporaryPair__']) {
                    input pairTargetKey(rid,slot,interaction,n),'enum',title:'Device set to select',options:['__unset__':'Choose…']+targetOptions(rid),required:false,submitOnChange:true
                    input pairLayoutKey(rid,slot,interaction,n),'enum',title:'Button layout to load',options:['__unset__':'Choose…']+profileSetOptions(rid),required:false,submitOnChange:true
                    if (!validPair(rid,pairTarget(rid,slot,interaction,n),pairLayout(rid,slot,interaction,n))) paragraph 'Choose both destinations. A locked destination must use its assigned device set.'
                }
                if (category in ['__temporary__','__temporaryPair__']) {
                    input "temporarySeconds_${rid}_${slot}_${interaction}_${n}",'number',title:'Return after inactivity (seconds)',range:'1..86400',defaultValue:15,required:false,submitOnChange:true
                }
                if (effective=='__compatible__') {
                    paragraph 'Use this advanced action to reuse a button across device types. For example, select Dimmer and Volume; HTDC chooses whichever works with the selected device set. If several work, the earliest created wins. Fixed or virtual profiles may always qualify.'
                    Map profiles=profilesFor(rid).collectEntries { pr -> [(pr.id.toString()):profileOption(pr)] }
                    layoutCompatibleIds(rid,slot,interaction,n).each { id -> if (!profiles.containsKey(id)) profiles[id]=profileNameFor(rid,id) }
                    input layoutCompatibleKey(rid,slot,interaction,n),'enum',title:'Candidate functions (earliest created compatible profile wins)',options:profiles,multiple:true,required:false,submitOnChange:true
                }
            }
        }
        section {

            href(name:'backSet',page:'profileSetPage',params:[rid:rid,slot:slot],title:"Back to ${profileSetLabel(rid,slot)}")
        }
    }
}
// Runtime check only. Do not build a display string or resolve profile names.
boolean hasLegacyButtonAction(String rid,String slot,String gesture,Integer button) {
    if (targetSlots(rid).any { targetButton(rid,it)==button && targetGesture(rid,it)==gesture && slotDevices(rid,it) }) return true
    if (profileSetSlots(rid).any { profileSetButton(rid,it)==button && profileSetGesture(rid,it)==gesture }) return true
    String id=cellProfile(rid,slot,gesture,button)
    if (id=='__none__') return false
    if (id!='0') return true
    def explicit=settings[standardKey(rid,gesture,button)]
    if (explicit!=null) return !standardProfileIds(rid,gesture,button).isEmpty()
    Map index=(state.legacyShortcutIndex ?: [:])[rid]
    index!=null ? !!index["${gesture}:${button}".toString()] : !standardProfileIds(rid,gesture,button).isEmpty()
}
// Describe the old execution chain for unconverted cells only.
String legacyButtonCell(String rid,String preview,String gesture,Integer button) {
    List lines=[]
    List targets=targetSlots(rid).findAll { targetButton(rid,it)==button && targetGesture(rid,it)==gesture && slotDevices(rid,it) }
    List sets=profileSetSlots(rid).findAll { profileSetButton(rid,it)==button && profileSetGesture(rid,it)==gesture }
    String target=targets ? targets[0] : null
    String linked=target ? targetProfileSet(rid,target) : null
    String effective=sets ? sets[0] : (linked ?: preview)
    if (target) lines << "Devices: ${targetLabel(rid,target)}"
    if (sets || linked) lines << "Layout: ${profileSetLabel(rid,effective)}"
    if (targets.size()>1) lines << 'Duplicate device-set interaction (first wins)'
    if (sets.size()>1) lines << 'Duplicate layout shortcut (first wins)'
    String id=cellProfile(rid,effective,gesture,button)
    if (id=='__none__') {
        if (lines) lines << 'No function selection'
    } else if (id!='0') lines << "Function: ${profileNameFor(rid,id)}"
    else {
        List ids=standardProfileIds(rid,gesture,button)
        if (ids) lines << "Function: ${ids.collect { profileNameFor(rid,it) }.join(' / ')}"
    }
    lines ? lines.join('\n') : '—'
}
String buttonCell(String rid,String preview,String interaction,Integer button) { layoutActionText(rid,preview,interaction,button) }
def buttonMapPage(params=null) {
    params=pageContext('buttonMapPage',params)
    String rid=uiRid(params)
    if (!rid) return invalidEditor('buttonMapPage')
    dynamicPage(name:'buttonMapPage',title:"${dialName(rid)} · Review button actions",nextPage:'dialPage') {
        section('Preview a button layout') {
            Map choices=['__active__':'Current button layout']+profileSetOptions(rid)
            String key="uiPreviewSet_${rid}"
            input key,'enum',title:'Preview (does not change the dial)',options:choices,defaultValue:'__active__',required:false,submitOnChange:true
            String saved=settings[key]?.toString()
            String preview=profileSetOptions(rid).containsKey(saved) ? saved : selectedProfileSet(rid)
            paragraph "Starting layout: ${profileSetLabel(rid,preview)}. Each new cell runs once. Arrows indicate a layout or device selection; they do not trigger another button action."
            paragraph setMatrix(rid,preview)
            (1..4).each { n -> List warnings=timingWarnings(rid,preview,n); if (warnings) paragraph "Button ${n}: ${assignmentReview(rid,preview,n)}" }
            paragraph 'Inherited assignments use Default buttons. No action blocks HTDC selection for that interaction, not physical button events.'
            href(name:'editLayout',page:'profileSetPage',params:[rid:rid,slot:preview],title:"Edit ${profileSetLabel(rid,preview)}")
        }
        section { backToDial(rid) }
    }
}
def dialBehaviorPage(params=null) {
    params=pageContext('dialBehaviorPage',params)
    String rid=uiRid(params)
    if (!rid) return invalidEditor('dialBehaviorPage')
    dynamicPage(name:'dialBehaviorPage',title:"${dialName(rid)} · Dial behavior",nextPage:'dialPage') {
        section('Default selections') {
            if (profileSetSlots(rid)) input "defaultProfileSet_${rid}",'enum',title:'Starting button layout',options:profileSetOptions(rid),defaultValue:'__global__',required:false,submitOnChange:true
            paragraph 'Default function, retention and inactivity are configured in each button layout, including Default buttons.'
        }
        section('Primary button event reporting') {
            input "primaryButtonReporting_${rid}",'enum',title:'Report standard button events on the Rotary Input device',options:['always':'Always (including layouts with a virtual button controller)','fallback':'Only when the active layout has no virtual button controller','never':'Never'],defaultValue:'always',required:false,submitOnChange:true
            paragraph 'Layout button controllers report independently. Raw diagnostic attributes and internal HTDC actions are unaffected.'
        }
        section('Button timing') {
            input "doubleMs_${rid}",'number',title:'Double-tap recognition window (ms)',range:'200..2000',defaultValue:750,required:false,submitOnChange:true
            paragraph 'A single push waits for the double-tap window unless the dial is turned or another button is pressed. Try 300 to 400 ms for a faster response if you can still double tap comfortably. Immediate press is faster but also runs on holds and double taps.'
        }
        section('Status') {
            def raw=rawDevice(rid)
            paragraph "Active function: ${raw?.currentValue('activeFunction') ?: 'None'} · Mode: ${raw?.currentValue('dialMode') ?: 'Not initialized'}"
            List unavailable=profilesFor(rid).findAll { !it.availableForTarget() }
            if (unavailable) paragraph "Unavailable for selected target: ${unavailable.collect { it.profileName() }.join(', ')}"
            if (raw?.currentValue('functionSelectionStatus')) paragraph "Last function selection: ${raw.currentValue('functionSelectionStatus')}"
            paragraph 'Use the Rotary Input device in Rule Machine or Button Controller to receive physical events and select device sets, button layouts or functions.'
        }
        section { backToDial(rid) }
    }
}
def removeSetPage(params=null) {
    params=pageContext('removeSetPage',params)
    String rid=uiRid(params); String slot=params?.slot?.toString(); String kind=params?.kind?.toString()
    if (!rid || !(kind in ['target','profile'])) return invalidEditor('removeSetPage')
    rememberListContext(rid,editorList(kind))
    if (kind=='profile' && slot=='__global__') {
        return dynamicPage(name:'removeSetPage',title:'Clear Default buttons?',nextPage:'profileSetsPage') {
            section {
                paragraph 'Clears all Default buttons actions, defaults and inactivity settings. Other layouts keep their explicit assignments. Inherited actions become No action.'
                input "clearDefaultButtons_${rid}",'button',title:'Confirm clear Default buttons',submitOnChange:true
                if (state.configNotice) paragraph state.configNotice
                href(name:'back',page:'profileSetsPage',params:[rid:rid],title:'Back to Button layouts')
            }
        }
    }
    if (!configuredSlots(rid,kind).contains(slot)) {
        return dynamicPage(name:'removeSetPage',title:'Set removed',nextPage:editorList(kind)) {
            section { paragraph(state.configNotice ?: 'This set is no longer available.'); href(name:'backList',page:kind=='target'?'deviceSetsPage':'profileSetsPage',params:[rid:rid],title:'Back to sets') }
        }
    }
    dynamicPage(name:'removeSetPage',title:"Remove ${setLabel(rid,kind,slot)}?",nextPage:editorList(kind)) {
        section('Confirm removal') {
            paragraph 'This removes the set, not the individual function profiles or Hubitat devices. Its ID will not be reused. Review any automations that refer to this set.'
            input "remove_${kind}_${rid}_${slot}",'button',title:'Confirm remove set',submitOnChange:true
            if (state.configNotice) paragraph state.configNotice
        }
        section {
            href(name:'backList',page:kind=='target'?'deviceSetsPage':'profileSetsPage',params:[rid:rid],title:'Back to sets')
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
    if (name.startsWith('confirmSetMembers_')) {
        String tail=name.substring('confirmSetMembers_'.length())
        int sep=tail.lastIndexOf('_')
        if (sep>0) confirmSetMembers(tail.substring(0,sep),tail.substring(sep+1))
        return
    }
    if (name.startsWith('clearDefaultButtons_')) {
        String rid=name.substring('clearDefaultButtons_'.length())
        clearDefaultButtons(rid);return
    }
    if (name.startsWith('duplicateObject_')) {
        List parts=name.split('_',3).toList()
        if (parts.size()==3) duplicateObject(parts[2],parts[1])
        return
    }
    if (name.startsWith('removeFunction_')) {
        String rid=name.substring('removeFunction_'.length())
        String id=settings["removeProfileChoice_${rid}".toString()]?.toString()
        if (id && removeFunctionProfile(rid,id)) app.removeSetting("removeProfileChoice_${rid}".toString())
        return
    }
    if (name=='restoreDials') { state.excludedDials=[];discoverDials();return }
    if (name=='resetAllConfig') { resetControllerConfiguration();return }
    if (name.startsWith('deleteDial_')) { removeDialConfiguration(name.substring(11),true);return }
    if (name.startsWith('copyDial_')) { copyDialConfiguration(name.substring(9));return }
    if (name.startsWith('create_')) {
        List parts=name.split('_',4).toList();if (parts.size()==4) createObject(parts[2],parts[1],parts[3]);return
    }
    if (name.startsWith('clearDraft_')) {
        List parts=name.split('_').toList();if (parts.size()==3) clearObjectDraft(parts[2],parts[1]);return
    }
    if (name=='saveFunctionDefaults') { saveFunctionDefaults();return }
    if (name=='clearFunctionDefaults') { clearFunctionDefaults();return }

    if (name.startsWith('newFunction_')) {
        String tail=name.substring(12)
        int sep=tail.indexOf('_')
        if (sep>0) addFunctionProfile(tail.substring(sep+1),tail.substring(0,sep))
        return
    }
    if (name.startsWith('duplicateFunction_')) {
        String rid=name.substring(18)
        if ((state.dials ?: [:]).containsKey(rid)) duplicateProfile(rid)
        return
    }
    if (name.startsWith('addTarget_')) { addConfiguredSet(name.substring(10),'target'); return }
    if (name.startsWith('addProfile_')) { addConfiguredSet(name.substring(11),'profile'); return }
    if (name.startsWith('remove_target_') || name.startsWith('remove_profile_')) {
        String kind=name.startsWith('remove_target_')?'target':'profile'
        String tail=name.substring(kind=='target'?14:15)
        int sep=tail.lastIndexOf('_')
        if (sep>0) removeConfiguredSet(tail.substring(0,sep),kind,tail.substring(sep+1))
        return
    }
    switch(name) {
        case 'authorize': authorizeBridge(); break
        case 'discover': discoverDials(); break
        case 'reconnect': if (state.ready) initialize(); break
        case 'duplicateProfile': duplicateProfile(); break
    }
}
String profileOption(pr) { "${pr.profileName()} · ${pr.functionTypeLabel()} · ${profileKindLabel(pr.profileKind())} [#${pr.id}]".toString() }
void duplicateProfile(String rid=null) {
    String sourceId=(rid ? settings["duplicateSource_${rid}".toString()] : settings.duplicateSource)?.toString()
    def source = (childApps ?: []).find { it.id.toString()==sourceId && (!rid || it.getDialId()==rid) }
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
        if (state.authorizedHost != host) { state.dials = [:]; state.buttons = [:]; state.excludedDials=[] }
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
        List excluded=state.excludedDials ?: []
        dials=dials.findAll { id,entry -> !excluded.contains(id) }
        buttons=buttons.findAll { id,entry -> dials.containsKey(entry.dial) }
        state.dials = dials; state.buttons = buttons
        state.notice = "Discovered ${dials.size()} rotary device(s). Existing profiles are retained."
        if (state.ready) initialize()
    } catch (Exception ex) { state.notice = 'Discovery failed. Verify authorization and bridge availability; existing devices were retained.'; log.warn 'HTDC discovery failed (credentials omitted).' }
}
void initialize() {
    migrateDeviceSelections()
    Map cfg = connectionConfig()
    if (!validHost() || !cfg.key || !cfg.enabled) { unsubscribe('dynamicTargetEvent'); (state.dials ?: [:]).keySet().each { rawDevice(it.toString())?.cancelModeTimeout() }; state.dialPolicies=[:]; bridgeDevice()?.stopListener(); return }
    def b = bridgeDevice() ?: addChildDevice('imdrewsf', 'HTDC Bridge Listener', prefix()+'bridge', [label: "${app.label ?: 'Hue Tap Dial'} listener", isComponent: false])
    (state.dials ?: [:]).each { rid, entry ->
        ensureRawDevice(rid.toString())
        configureTargetSelection(rid.toString())
        configureProfileSetSelection(rid.toString())
        configureDial(rid.toString())
    }
    configureTargetSubscriptions()
    b.startListener()
}
Map dialOptions() { (state.dials ?: [:]).collectEntries { rid, d -> [(rid): "${d.name} (${rid.take(8)})".toString()] } }
def rawDevice(String rid) { rid ? getChildDevice(prefix()+rid) : null }
def ensureRawDevice(String rid) {
    if (!(state.dials ?: [:]).containsKey(rid)) return null
    rawDevice(rid) ?: addChildDevice('imdrewsf','HTDC Rotary Input',prefix()+rid,[label:"${dialName(rid)} · Rotary input",isComponent:false])
}
// All profile endpoints are true device children of the dial, not app children.
def profileDeviceFor(String rid,String dni) { rawDevice(rid)?.profileChild(dni) }
def ensureProfileDeviceFor(String rid,String dni,String driver,String label) {
    def raw=ensureRawDevice(rid)
    if (!raw) throw new IllegalStateException('Tap Dial unavailable')
    raw.ensureProfileChild(dni,driver,label)
}
void removeProfileDeviceFor(String rid,String dni) { rawDevice(rid)?.removeProfileChild(dni) }
def companionCommandFromRaw(String rawDni,String childDni,String operation,value=null) {
    String rid=dialIdFromDni(rawDni)
    if (!rid || !(state.dials ?: [:]).containsKey(rid) || !childDni?.startsWith('htdc-profile-')) return null
    String id=childDni.substring('htdc-profile-'.length())
    def pr=(childApps ?: []).find { it.id.toString()==id && it.getDialId()==rid }
    if (!pr) return null
    // Read metadata even for a paused profile so its displayed values remain correct.
    if (operation=='modeName') return pr.modeName()
    if (operation=='fanValue') return pr.fanValue(value as Number)
    // Preserve the profile app's own command/availability rules. In particular,
    // Stop Position Change must remain usable even if the profile is paused.
    if (state.maintenanceBusy==true && operation!='cancelMovement') return null
    switch(operation) {
        case 'selectThis': pr.selectThis();break
        case 'externalValue': pr.externalValue(value as Number);break
        case 'externalSpeed': pr.externalSpeed(value?.toString());break
        case 'nextSpeed': pr.nextSpeed();break
        case 'cancelMovement': pr.cancelMovement();break
    }
    null
}
void configureButtonDevices(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    Map desired=profileSetOptions(rid).findAll { slot,name -> settings["layoutButtonDevice_${rid}_${slot}".toString()]==true }
    String policy=settings["primaryButtonReporting_${rid}".toString()]?.toString() ?: 'always'
    raw.syncLayoutChildren(desired,selectedProfileSet(rid),policy)
}
List profilesFor(String rid) { (childApps ?: []).findAll { it.getDialId() == rid && it.profileEnabled() }.sort { it.id as Long } }
// The ID is local metadata. Avoid calling every child app for a known ID.
def profileById(String rid,String id) {
    if (!id || id.startsWith('__')) return null
    def pr=(childApps ?: []).find { it.id.toString()==id }
    pr && pr.getDialId()==rid && pr.profileEnabled() ? pr : null
}
Map timeoutOptions(String rid) { selectionTypeOptions(true) }
String layoutIdleAction(String rid,String slot) {
    String saved=settings["layoutIdleAction_${rid}_${slot}".toString()]?.toString()
    String category=settings[idleTypeKey(rid,slot)]?.toString()
    if (!category && !saved) return '__none__'
    resolvedSelection(category ?: selectionType(saved),saved,idleDestinationStem(rid,slot))
}
Integer layoutIdleSeconds(String rid,String slot) { Math.max(1,Math.min(86400,(settings["layoutIdleSeconds_${rid}_${slot}".toString()] ?: 15) as Integer)) }
Integer doubleWindow(String rid) { Math.max(200, Math.min(2000, (settings["doubleMs_${rid}".toString()] ?: 750) as Integer)) }
def defaultForProfileSet(String rid,String slot) {
    String id=settings["layoutLoadFunction_${rid}_${slot}".toString()]?.toString()
    if (!id || id=='__none__') return null
    eligibleDefault(rid,slot,selectedTarget(rid))
}
def defaultProfileFor(String rid) { defaultForProfileSet(rid,selectedProfileSet(rid)) }

String dialIdFromDni(String dni) { dni?.startsWith(prefix()) ? dni.substring(prefix().length()) : null }
boolean dialLocked(String rid) { rawDevice(rid)?.currentValue('activeProfileId')?.toString() == '__locked__' }
boolean dialIncompatible(String rid) { rawDevice(rid)?.currentValue('activeProfileId')?.toString() == '__incompatible__' }
boolean dialWaiting(String rid) { rawDevice(rid)?.currentValue('activeProfileId')?.toString() == '__waiting__' }
def activeProfile(String rid) {
    String selected = rawDevice(rid)?.currentValue('activeProfileId')?.toString()
    if (selected in ['__locked__','__incompatible__','__waiting__']) return null
    def found = profileById(rid,selected)
    found && found.availableForTarget() ? found : null
}
void publishSelection(String rid, selected, boolean locked=false, boolean incompatible=false, boolean waiting=false, boolean refreshOptions=true) {
    def raw = rawDevice(rid); if (!raw) return
    String id = locked ? '__locked__' : (waiting ? '__waiting__' : (incompatible ? '__incompatible__' : (selected?.id?.toString() ?: '')))
    String name = (locked || waiting) ? 'Disabled — select function' : (incompatible ? 'Disabled — select compatible function' : (selected?.profileName() ?: 'None'))
    String set=selected?.usesDeviceSet() ? selected.outputSetId() : null
    raw.updateControlledSet(set ? targetLabel(rid,set) : 'None',set ?: '')
    raw.updateActiveFunction(id,name)
    if (refreshOptions) publishFunctionOptions(rid)
}
void publishFunctionOptions(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    List available=[]; List unavailable=[]
    profilesFor(rid).each { pr ->
        String label="${pr.id}: ${pr.profileName()}".toString()
        if (pr.availableForTarget()) available << label; else unavailable << label
    }
    raw.updateFunctionOptions(available.join(' | '),unavailable.join(' | '))
}
// Device selection only prepares the active function. Refresh the other
// companion values and descriptive lists after the dial has gone quiet.
Map deferredSelectionRefreshFromRaw(String dni,Map work=null) {
    String rid=dialIdFromDni(dni)
    if (!rid || settings.enabled==false || state.maintenanceBusy==true || !(state.dials ?: [:]).containsKey(rid)) return null
    def raw=rawDevice(rid); if (!raw) return null
    // Process just one profile per scheduler invocation so a new interaction
    // never waits behind a long batch of background synchronization calls.
    if (work==null) work=[remaining:profilesFor(rid).collect { it.id.toString() },available:[],unavailable:[]]
    List remaining=work.remaining ?: []
    if (remaining) {
        String id=remaining.remove(0).toString()
        def pr=profileById(rid,id)
        if (pr) {
            String selected=raw.currentValue('activeProfileId')?.toString()
            try {
                if (id!=selected && pr.usesSharedTarget()) pr.sharedTargetChanged()
                String label="${id}: ${pr.profileName()}".toString()
                if (pr.availableForTarget()) work.available << label;else work.unavailable << label
            } catch(Exception ex) { log.warn "HTDC background profile sync failed: ${ex.message}" }
        }
    }
    if (remaining) { work.remaining=remaining;return work }
    raw.updateFunctionOptions(work.available.join(' | '),work.unavailable.join(' | '))
    null
}
void blockIncompatible(String rid, String reason) {
    def raw = rawDevice(rid); if (!raw) return
    publishSelection(rid,null,false,true,false)
    raw.requestSelectionRefresh()
    raw.markIdle()
    raw.reportFunctionSelection(reason)
}
void refreshActive(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    String stored=raw.currentValue('activeProfileId')?.toString()
    if (dialLocked(rid)) { publishSelection(rid,null,true); return }
    if (dialWaiting(rid)) { publishSelection(rid,null,false,false,true); return }
    if (dialIncompatible(rid)) { publishSelection(rid,null,false,true); return }
    def configured=profileById(rid,stored)
    if (configured && !configured.availableForTarget()) {
        configured.discardPendingRotation()
        blockIncompatible(rid,"${configured.profileName()} is unavailable for its device set.")
        return
    }
    if (!configured && stored) { publishSelection(rid,null,false,false,true); return }
    publishSelection(rid,configured)
}
Map layoutTimerPolicy(String rid,String slot) {
    [layout:slot,visit:temporaryVisit(rid),action:layoutIdleAction(rid,slot),seconds:layoutIdleSeconds(rid,slot),
        target:settings["idleTarget_${rid}_${slot}".toString()]?.toString(),destination:settings["idleLayout_${rid}_${slot}".toString()]?.toString(),candidates:settings["idleCompatible_${rid}_${slot}".toString()]?.toString()]
}
void rememberTimerPolicy(String rid) {
    Map saved=state.dialPolicies ?: [:]
    Map policy=layoutTimerPolicy(rid,selectedProfileSet(rid))
    if (saved[rid]!=policy) { saved[rid]=policy; state.dialPolicies=saved }
}
void configureDial(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    rebuildLegacyShortcutIndex(rid)
    String slot=selectedProfileSet(rid)
    Map saved=state.dialPolicies ?: [:]
    Map policy=layoutTimerPolicy(rid,slot)
    boolean changed=saved[rid]!=policy
    saved[rid]=policy; state.dialPolicies=saved
    raw.configureModePolicy((policy.action=='__none__' || selectionPrefixes().containsKey(policy.action))?'keep':'action',policy.seconds as Integer,doubleWindow(rid))
    refreshActive(rid)
    if (changed) armTimeout(rid)
    raw.checkModeTimeout()
}
void profileChanged(String rid) { if (rid) { rebuildLegacyShortcutIndex(rid);rebuildReferenceIndex();refreshActive(rid) } }
void rebuildLegacyShortcutIndex(String rid) {
    Map indexes=state.legacyShortcutIndex ?: [:]
    Map keys=[:]
    allProfilesFor(rid).each { pr ->
        int n=pr.selectionButton()
        if (n in (1..4)) keys["${pr.selectionGesture()}:${n}".toString()]=true
    }
    indexes[rid]=keys;state.legacyShortcutIndex=indexes
}
void rebuildReferenceIndex() {
    Map index=[:]
    (childApps ?: []).each { pr ->
        if (pr.profileEnabled()) {
            try {
                pr.referenceEventAttributes().each { attr ->
                    List ids=index[attr] ?: [];ids << pr.id.toString();index[attr]=ids
                }
            } catch(Exception ex) { List ids=index['*'] ?: [];ids << pr.id.toString();index['*']=ids;log.warn "HTDC could not index a profile for feedback: ${ex.message}" }
        }
    }
    state.referenceIndex=index
}
// Shared target sets use the parent app's authorized device selections. Slot IDs
// are stable numbers; labels can change without changing the assignment.
// Preserve the existing numeric IDs and settings on upgrade. Explicit lists
// are created only after an add/remove. A deleted ID is never recycled, so a
// rule or stale link cannot unexpectedly control a different set.
List legacySlots(String rid,String kind) {
    String key=kind=='target'?"targetCount_${rid}":"profileSetCount_${rid}"
    int count=Math.max(0,Math.min(16,(settings[key] ?: 0) as Integer))
    count>0 ? (1..count).collect { it.toString() } : []
}
String configSlotKey(String rid,String kind) { "${kind}:${rid}".toString() }
List configuredSlots(String rid,String kind) {
    Map records=state.configuredSets ?: [:]
    Map record=records[configSlotKey(rid,kind)]
    record!=null ? (record.slots ?: []).collect { it.toString() } : legacySlots(rid,kind)
}
void clearDefaultButtons(String rid) {
    if (!(state.dials ?: [:]).containsKey(rid)) return
    String slot='__global__'
    uiGestures().each { g -> (1..4).each { n ->
        app.removeSetting(actionTypeKey(rid,slot,g,n as Integer))
        selectionPrefixes().keySet().each { kind -> app.removeSetting(selectionDestinationKey(actionDestinationStem(rid,slot,g,n as Integer),kind)) }
        app.removeSetting(layoutCompatibleKey(rid,slot,g,n as Integer))
        app.removeSetting(pairTargetKey(rid,slot,g,n as Integer))
        app.removeSetting(pairLayoutKey(rid,slot,g,n as Integer))
        app.removeSetting("temporarySeconds_${rid}_${slot}_${g}_${n}".toString())
        app.updateSetting(layoutActionKey(rid,slot,g,n as Integer),[type:'enum',value:'__none__'])
    } }
    app.removeSetting(idleTypeKey(rid,slot))
    selectionPrefixes().keySet().each { kind -> app.removeSetting(selectionDestinationKey(idleDestinationStem(rid,slot),kind)) }
    ['layoutTarget','layoutLockDevice','layoutLoadFunction','retainDevice','retainLayout','layoutIdleAction','layoutIdleSeconds','idleTarget','idleLayout','idleCompatible'].each { key ->
        app.removeSetting("${key}_${rid}_${slot}".toString())
    }
    if (selectedProfileSet(rid)==slot) changeSelection(rid,selectedTarget(rid),slot,true,true,false,true)
    state.configNotice='Default buttons cleared.'
}
void addConfiguredSet(String rid,String kind) { allocateConfiguredSet(rid,kind) }
String allocateConfiguredSet(String rid,String kind) {
    if (!(state.dials ?: [:]).containsKey(rid) || !(kind in ['target','profile'])) return null
    List slots=configuredSlots(rid,kind)
    if (slots.size()>=16) { state.configNotice='Limit of 16 sets reached.'; return null }
    Map all=state.configuredSets ?: [:]
    String key=configSlotKey(rid,kind)
    String oldCount=kind=='target'?"targetCount_${rid}":"profileSetCount_${rid}"
    String stem=kind=='target'?'targetName_':'profileSetName_'
    boolean legacy=slots || settings[oldCount]!=null || (1..16).any { settings["${stem}${rid}_${it}".toString()]!=null }
    Map record=all[key] ?: [slots:slots,next:(legacy?17:1)] // never recycle dormant legacy IDs
    int next=Math.max(1,(record.next ?: 17) as Integer)
    String slot=next.toString()
    all[key]=[slots:slots+[slot],next:next+1]
    state.configuredSets=all
    if (kind=='profile') {
        List fresh=state.newIsolatedProfileSets ?: []
        state.newIsolatedProfileSets=(fresh+["${rid}:${slot}".toString()]).unique()
        state.buttonLayoutPresets=((state.buttonLayoutPresets ?: [])+["${rid}:${slot}".toString()]).unique()
    }
    state.configNotice="Added ${setLabel(rid,kind,slot)}."
    slot
}
void removeConfiguredSet(String rid,String kind,String slot) {
    if (!(state.dials ?: [:]).containsKey(rid) || !(kind in ['target','profile'])) return
    List slots=configuredSlots(rid,kind)
    if (!slots.contains(slot)) return
    // Never let a pending relative rotation be sent to a fallback target after removal.
    if (kind=='target') profilesFor(rid).findAll { it.usesDeviceSet() && it.outputSetId()==slot }.each { it.discardPendingRotation() }
    String name=setLabel(rid,kind,slot)
    Map all=state.configuredSets ?: [:]
    String key=configSlotKey(rid,kind)
    Map record=all[key] ?: [slots:slots,next:17]
    all[key]=[slots:slots.findAll { it!=slot },next:Math.max(1,(record.next ?: 17) as Integer)]
    state.configuredSets=all
    if (kind=='profile') {
        app.removeSetting("layoutButtonDevice_${rid}_${slot}".toString())
        state.newIsolatedProfileSets=(state.newIsolatedProfileSets ?: []).findAll { it!="${rid}:${slot}".toString() }
        state.buttonLayoutPresets=(state.buttonLayoutPresets ?: []).findAll { it!="${rid}:${slot}".toString() }
    }
    if (kind=='target') {
        String nativeKey=nativeSetKey(rid,slot)
        app.removeSetting(nativeKey);app.removeSetting(memberKey(rid,slot))
        state.nativeDeviceSets=(state.nativeDeviceSets ?: []).findAll { it!=nativeKey }
        state.deviceSetMigrationFailures=(state.deviceSetMigrationFailures ?: []).findAll { it!=nativeKey }
        Map members=state.deviceMembership ?: [:];members.remove(memberKey(rid,slot));state.deviceMembership=members
        String ref=targetReferenceSettingKey(rid,slot);app.removeSetting(ref)
        Map refs=state.deviceReferenceDefaults ?: [:];refs.remove(ref);state.deviceReferenceDefaults=refs
        cleanupLegacyDeviceSelections()
    }
    // Other stored preferences for the removed ID are dormant; IDs are never reused.
    state.configNotice="Removed ${name}. Existing device and function profiles were retained."
    if (rawDevice(rid)) {
        if (kind=='target') {
            if (rawDevice(rid)?.currentValue('activeTargetId')?.toString()==slot) changeSelection(rid,'',selectedProfileSet(rid))
            configureTargetSubscriptions()
        }
        configureProfileSetSelection(rid)
        refreshActive(rid)
    }
}
List targetSlots(String rid) { configuredSlots(rid,'target') }
String targetLabel(String rid,String slot) { settings["targetName_${rid}_${slot}".toString()]?.toString()?.trim() ?: "Device set ${slot}".toString() }
// Preserve exactly the previous selection field for upgraded sensor-category
// slots; both legacy keys now use an unrestricted picker. Never merge dormant
// selections from the other old category, which may contain stale devices.
String targetSettingKey(String rid,String slot) {
    String k="${rid}_${slot}"
    List legacy = state.legacySensorTargetKeys ?: []
    if (settings["targetPicker_${k}".toString()]=='sensor' && !legacy.contains(k)) {
        legacy << k; state.legacySensorTargetKeys=legacy
    }
    legacy.contains(k) ? "targetSensors_${k}".toString() : "targetDevices_${k}".toString()
}
List physicalDevices(value) {
    List items=value instanceof Collection ? value.toList() : (value ? [value] : [])
    items.findAll { item -> try { item && item.id!=null && !item.deviceNetworkId?.startsWith('htdc-') } catch (Exception ignored) { false } }.unique { it.id.toString() }
}
String nativeSetKey(String rid,String slot) { "setDevices_${rid}_${slot}".toString() }
String memberKey(String rid,String slot) { "targetMembers_${rid}_${slot}".toString() }
List choiceIds(value) {
    (value instanceof Collection?value.toList():(value!=null?[value]:[])).collect { it.toString() }.findAll { it!='__empty__' }.unique()
}
List selectedDevicesFor(String key) {
    List devices=physicalDevices(settings[key])
    if (!devices) {
        try { devices=physicalDevices(app.getSetting(key)) } catch(Exception ignored) {}
    }
    devices
}
List selectedIdsFor(String key) { selectedDevicesFor(key).collect { it.id.toString() } }
List reportedNativeIds(value) {
    List values=value instanceof Collection ? value.toList() : (value!=null?[value]:[])
    values.collect { item ->
        if (item instanceof Number || item instanceof CharSequence) return item.toString()
        try { return item?.id?.toString() } catch(Exception ignored) { return null }
    }.findAll { it && it ==~ /[0-9]+/ }.unique()
}
boolean requiresLegacyMembership(String rid,String slot) {
    String key=nativeSetKey(rid,slot)
    if ((state.nativeDeviceSets ?: []).contains(key)) return false
    String old=memberKey(rid,slot)
    settings[old]!=null || (state.deviceMembership ?: [:]).containsKey(old) ||
        settings[targetSettingKey(rid,slot)]!=null
}
List legacyMemberIds(String rid,String slot) {
    String key=memberKey(rid,slot)
    if (settings[key]!=null) return choiceIds(settings[key])
    Map stored=state.deviceMembership ?: [:]
    if (stored.containsKey(key)) return choiceIds(stored[key])
    selectedIdsFor(targetSettingKey(rid,slot))
}
List legacySourceDevices() {
    // Only used until old configurations have been migrated. No user-facing
    // shared authorization list is required for new configurations.
    List all=selectedDevicesFor('htdcAuthorizedDevices')
    settings.keySet().collect { it.toString() }.findAll { it.startsWith('targetDevices_') || it.startsWith('targetSensors_') }.each { key ->
        all.addAll(selectedDevicesFor(key))
    }
    all.unique { it.id.toString() }
}
List memberIds(String rid,String slot) {
    requiresLegacyMembership(rid,slot) ? legacyMemberIds(rid,slot) : selectedIdsFor(nativeSetKey(rid,slot))
}
List slotDevices(String rid,String slot) {
    if (!targetSlots(rid).contains(slot)) return []
    if (!requiresLegacyMembership(rid,slot)) return selectedDevicesFor(nativeSetKey(rid,slot))
    List ids=legacyMemberIds(rid,slot)
    legacySourceDevices().findAll { ids.contains(it.id.toString()) }
}
void markNativeSet(String rid,String slot) {
    String key=nativeSetKey(rid,slot)
    state.nativeDeviceSets=((state.nativeDeviceSets ?: [])+[key]).unique()
    state.deviceSetMigrationFailures=(state.deviceSetMigrationFailures ?: []).findAll { it!=key }
    String old=memberKey(rid,slot)
    Map saved=state.deviceMembership ?: [:];saved.remove(old);state.deviceMembership=saved
    app.removeSetting(old)
}
void rememberSetMembers(String rid,String slot,List ids,boolean migrating=false) {
    String key=nativeSetKey(rid,slot)
    List wanted=ids.collect { it.toString() }.unique()
    // Capability preferences require ID values, not DeviceWrapper objects.
    // Validate readback before discarding any old source configuration.
    if (wanted.any { !(it ==~ /[0-9]+/) }) throw new IllegalArgumentException('Invalid member device ID.')
    if (wanted) app.updateSetting(key,[type:'capability.*',value:wanted.collect { it.toLong() }])
    else app.removeSetting(key)
    List actual=reportedNativeIds(settings[key])
    try {
        def reported=app.getSetting(key)
        if (reported!=null) actual=reportedNativeIds(reported)
    } catch(Exception ignored) {}
    if (actual.toSet()!=wanted.toSet()) throw new IllegalStateException('Hub did not retain the member device selection. Choose the members directly and retry.')
    if (migrating && selectedIdsFor(key).toSet()!=wanted.toSet())
        throw new IllegalStateException('Native device objects are not available yet; previous membership retained.')
    markNativeSet(rid,slot)
}
List knownTargetDials() {
    List ids=(state.dials ?: [:]).keySet().collect { it.toString() }
    ids.addAll((state.configuredSets ?: [:]).keySet().findAll { it.toString().startsWith('target:') }.collect { it.toString().substring(7) })
    ids.addAll(settings.keySet().findAll { it.toString().startsWith('targetCount_') }.collect { it.toString().substring(12) })
    ids.unique()
}
void cleanupLegacyDeviceSelections() {
    // A previous native device input may still authorize a member of a
    // different old set. Retire all legacy permissions only after every
    // configured set (including temporarily undiscovered dials) is native.
    if (knownTargetDials().any { rid -> targetSlots(rid).any { slot -> requiresLegacyMembership(rid,slot) } }) return
    settings.keySet().collect { it.toString() }.findAll { key ->
        key=='htdcAuthorizedDevices' || ['targetDevices_','targetSensors_','targetMembers_','targetPicker_'].any { key.startsWith(it) }
    }.each { app.removeSetting(it) }
    state.deviceMembership=[:];state.legacySensorTargetKeys=[]
}
void migrateDeviceSelections() {
    if (state.maintenanceBusy==true) return
    knownTargetDials().each { rid ->
        targetSlots(rid).each { slot ->
            String key=nativeSetKey(rid,slot)
            if (!requiresLegacyMembership(rid,slot)) return
            List ids=legacyMemberIds(rid,slot)
            if ((state.deviceSetMigrationFailures ?: []).contains(key)) {
                // A previous write can become visible on a later app render.
                // Never replace a user's newly edited native picker on retry.
                if (selectedIdsFor(key).toSet()==ids.toSet()) markNativeSet(rid,slot)
                return
            }
            try {
                if (slotDevices(rid,slot).collect { it.id.toString() }.toSet()!=ids.toSet())
                    throw new IllegalStateException('One or more previous member devices are unavailable.')
                rememberSetMembers(rid,slot,ids,true)
            } catch(Exception ex) {
                state.deviceSetMigrationFailures=((state.deviceSetMigrationFailures ?: [])+[key]).unique()
                log.warn 'HTDC: a previous device set needs member selection confirmation. Existing membership was retained.'
            }
        }
    }
    cleanupLegacyDeviceSelections()
}
void confirmSetMembers(String rid,String slot) {
    if (!targetSlots(rid).contains(slot) || !requiresLegacyMembership(rid,slot)) return
    markNativeSet(rid,slot)
    cleanupLegacyDeviceSelections()
    configureTargetSelection(rid);configureProfileSetSelection(rid);refreshActive(rid);configureTargetSubscriptions()
    state.configNotice='Member devices saved.'
}
void deviceMembershipInput(String key) {
    input key,'capability.*',title:'Devices in this set',multiple:true,required:false,submitOnChange:true,showFilter:true
    paragraph 'Select the devices this set should control. HTDC companion devices are excluded.'
}
Map targetOptions(String rid) { targetSlots(rid).findAll { slotDevices(rid,it) }.collectEntries { [(it):targetLabel(rid,it)] } }
Integer targetButton(String rid,String slot) { (settings["targetButton_${rid}_${slot}".toString()] ?: '0') as Integer }
String targetGesture(String rid,String slot) { settings["targetGesture_${rid}_${slot}".toString()]?.toString() ?: 'push' }
String selectedTarget(String rid) {
    def stored=rawDevice(rid)?.currentValue('activeTargetId')
    String slot=stored!=null ? stored.toString() : settings["defaultTarget_${rid}".toString()]?.toString()
    slot && slotDevices(rid,slot) ? slot : ''
}
List selectedTargetDevices(String rid) { slotDevices(rid,selectedTarget(rid)) }
// The preference belongs to a dial and set, not to an individual function.
String targetReferenceSettingKey(String rid,String slot) { "targetReference_${rid}_${slot}".toString() }
void setReference(String rid,String slot,String id) {
    String key=targetReferenceSettingKey(rid,slot)
    Map refs=state.deviceReferenceDefaults ?: [:]
    refs[key]=id;state.deviceReferenceDefaults=refs
    try { app.updateSetting(key,[type:'enum',value:id]) } catch(Exception ex) { log.warn 'HTDC: native reference preference could not be seeded; using stored reference ID.' }
}
String selectedTargetReferenceId(String rid) { targetReferenceId(rid,selectedTarget(rid)) }
String targetReferenceId(String rid,String slot) {
    if (!slot) return null
    String key=targetReferenceSettingKey(rid,slot)
    String preferred=(settings[key] ?: (state.deviceReferenceDefaults ?: [:])[key])?.toString()
    if (!preferred || preferred=='__auto__') return null
    // Ignore stale selections after devices are removed or a set becomes empty.
    slotDevices(rid,slot).any { it.id.toString()==preferred } ? preferred : null
}
String selectedTargetKey(String rid) { targetSetKey(rid,selectedTarget(rid)) }
Map profileTargetContext(String rid,String fixedSlot,boolean dynamic) {
    String slot=fixedSlot
    if (dynamic) {
        def stored=rawDevice(rid)?.currentValue('activeTargetId')
        slot=stored!=null ? stored.toString() : settings["defaultTarget_${rid}".toString()]?.toString()
    }
    List devices=slot ? slotDevices(rid,slot) : []
    if (!slot || !targetSlots(rid).contains(slot) || (dynamic && !devices)) return [key:'',devices:[],referenceId:null]
    String prefKey=targetReferenceSettingKey(rid,slot)
    String preferred=(settings[prefKey] ?: (state.deviceReferenceDefaults ?: [:])[prefKey])?.toString()
    [key:"${slot}:${devices.collect { it.id.toString() }.sort().join(',')}".toString(),devices:devices,
        referenceId:preferred && preferred!='__auto__' && devices.any { it.id.toString()==preferred } ? preferred : null]
}
String targetSetKey(String rid,String slot) {
    slot && targetSlots(rid).contains(slot) ? "${slot}:${slotDevices(rid,slot).collect { it.id.toString() }.sort().join(',')}".toString() : ''
}
void publishTarget(String rid,String slot) {
    rawDevice(rid)?.updateTargets(targetOptions(rid).collect { id,name -> "${id}: ${name}" }.join(' | '),slot ?: '',slot ? targetLabel(rid,slot) : 'None')
}
void configureTargetSelection(String rid) {
    publishTarget(rid,selectedTarget(rid))
    profilesFor(rid).findAll { it.usesDeviceSet() }.each { pr -> pr.sharedTargetChanged() }
}

// Profile sets are independent of target selection and child app configuration.
// Each mapping references a stable child ID, never rewrites global assignments.
Map buttonOptions() { ['0':'No button shortcut','1':'Button 1','2':'Button 2','3':'Button 3','4':'Button 4'] }
Map gestureOptions() { [initial:'Immediate press',push:'Single push',held:'Long press / hold',double:'Double tap',released:'Release'] }
List profileSetSlots(String rid) { configuredSlots(rid,'profile') }
String profileSetLabel(String rid,String slot) {
    slot=='__global__' ? 'Default buttons' : (settings["profileSetName_${rid}_${slot}".toString()]?.toString()?.trim() ?: "Button layout ${slot}".toString())
}
Map profileSetOptions(String rid) {
    Map opts=['__global__':'Default buttons']
    profileSetSlots(rid).each { slot -> opts[slot]=profileSetLabel(rid,slot) }
    opts
}
Integer profileSetButton(String rid,String slot) { (settings["profileSetButton_${rid}_${slot}".toString()] ?: '0') as Integer }
String profileSetGesture(String rid,String slot) { settings["profileSetGesture_${rid}_${slot}".toString()]?.toString() ?: 'double' }
List profileSetRows(String rid,String slot) {
    int count=Math.max(0,Math.min(20,(settings["profileSetMapCount_${rid}_${slot}".toString()] ?: 0) as Integer))
    count>0 ? (1..count).collect { it.toString() } : []
}
Integer profileSetMapButton(String rid,String slot,String row) { (settings["profileSetMapButton_${rid}_${slot}_${row}".toString()] ?: '0') as Integer }
String profileSetMapGesture(String rid,String slot,String row) { settings["profileSetMapGesture_${rid}_${slot}_${row}".toString()]?.toString() ?: 'push' }
String profileSetMapProfile(String rid,String slot,String row) { settings["profileSetMapProfile_${rid}_${slot}_${row}".toString()]?.toString() ?: '0' }
List profileSetMappings(String rid,String slot) {
    if (!profileSetSlots(rid).contains(slot)) return []
    List legacy=profileSetRows(rid,slot).collect { row ->
        [row:row,button:profileSetMapButton(rid,slot,row),gesture:profileSetMapGesture(rid,slot,row),profile:profileSetMapProfile(rid,slot,row)]
    }.findAll { it.button in (1..4) && it.profile!='0' }
    // The editor overrides a specific gesture cell. Untouched cells retain
    // their legacy mappings and precedence, including the automatic-default
    // order. An explicit zero removes the override and the old mapping.
    List out=[]
    Set handled=[] as Set
    legacy.each { m ->
        String key=matrixKey(rid,slot,m.gesture,m.button as Integer)
        String value=settings[key]?.toString()
        if (!value) out << m
        else if (!handled.contains(key) && value!='0') out << [row:m.row,button:m.button,gesture:m.gesture,profile:value]
        handled.add(key)
    }
    uiGestures().each { g -> (1..4).each { n ->
        String key=matrixKey(rid,slot,g,n)
        String value=settings[key]?.toString()
        if (!handled.contains(key) && value && value!='0') out << [row:"cell_${g}_${n}".toString(),button:n,gesture:g,profile:value]
    } }
    out
}
List profileSetMemberIds(String rid,String slot) {
    if (!validLayout(rid,slot)) return []
    List ids=[]
    // Preserve pre-upgrade ordering for untouched cells. New explicit actions
    // replace their old function mapping even for defaults and retention.
    profileSetMappings(rid,slot).unique { "${it.button}:${it.gesture}".toString() }.each { m ->
        if (layoutAction(rid,slot,m.gesture,m.button as Integer)=='__legacy__' && !(m.profile in ['__none__','0'])) ids << m.profile
    }
    uiGestures().each { g -> (1..4).each { n ->
        String source=slot
        String action=layoutAction(rid,source,g,n)
        if (action=='__main__' && source!='__global__') { source='__global__'; action=layoutAction(rid,source,g,n) }
        if (action.startsWith('function:')) ids << action.substring(9)
        else if (action=='__compatible__') ids.addAll(layoutCompatibleIds(rid,source,g,n))
        else if (action=='__legacy__' && source=='__global__' && slot!='__global__') ids.addAll(standardProfileIds(rid,g,n))
    } }
    ids.unique()
}
String targetProfileSet(String rid,String target) { null } // Device sets never select layouts.
String defaultProfileSet(String rid) {
    String slot=settings["defaultProfileSet_${rid}".toString()]?.toString()
    profileSetOptions(rid).containsKey(slot) ? slot : '__global__'
}
String selectedProfileSet(String rid) {
    String saved=rawDevice(rid)?.currentValue('activeProfileSetId')?.toString()
    validLayout(rid,saved) ? saved : defaultProfileSet(rid)
}

void publishProfileSet(String rid,String slot) {
    def raw=rawDevice(rid); if (!raw) return
    Map opts=profileSetOptions(rid)
    raw.updateProfileSets(opts.collect { id,name -> "${id}: ${name}" }.join(' | '),slot,opts[slot] ?: 'Default buttons')
}
// Resolve the actual function mapped at an interaction, including Main
// inheritance and first-compatible lists. Navigation actions are not functions.
List mappedIdsAt(String rid,String slot,String gesture,Integer number) {
    String source=slot; String action=layoutAction(rid,source,gesture,number)
    if (action=='__main__' && source!='__global__') {
        source='__global__'; action=layoutAction(rid,source,gesture,number)
    }
    if (action.startsWith('function:')) return [action.substring(9)]
    if (action=='__compatible__') return layoutCompatibleIds(rid,source,gesture,number)
    if (action=='__legacy__') {
        boolean nav=targetSlots(rid).any { targetButton(rid,it)==number && targetGesture(rid,it)==gesture && slotDevices(rid,it) } ||
            profileSetSlots(rid).any { profileSetButton(rid,it)==number && profileSetGesture(rid,it)==gesture }
        if (nav) return []
        String id=cellProfile(rid,source,gesture,number)
        if (id=='__none__') return []
        return id!='0'?[id]:standardProfileIds(rid,gesture,number)
    }
    []
}
List mappedProfileIds(String rid,String slot) {
    uiGestures().collectMany { g -> (1..4).collectMany { n -> mappedIdsAt(rid,slot,g,n as Integer) } }.unique()
}
boolean compatibleWithSet(pr,String target) { pr && pr.availableForDeviceSet(target ?: '') }
String mappedFunctionAt(String rid,String slot,String gesture,Integer number,String target=null) {
    List ids=mappedIdsAt(rid,slot,gesture,number)
    String chosen=target==null?selectedTarget(rid):target
    if (!ids) return null
    ids.collect { profileById(rid,it.toString()) }.findAll { it }.sort { it.id as Long }.find { compatibleWithSet(it,chosen) }?.id?.toString()
}
def eligibleDefault(String rid,String layout,String target) {
    String id=settings["layoutLoadFunction_${rid}_${layout}".toString()]?.toString()
    if (!id || id=='__none__') return null
    def pr=profileById(rid,id)
    compatibleWithSet(pr,target)?pr:null
}
def retainedFunction(String rid,old,String previousLayout,String layout,String previousTarget,String target,boolean layoutChanged) {
    if (!old || !compatibleWithSet(old,target)) return null
    String k="${rid}_${layout}"
    if (previousTarget!=target && settings["retainDevice_${k}".toString()]!=true) return null
    if (layoutChanged) {
        if (settings["retainLayout_${k}".toString()]!=true || !validLayout(rid,previousLayout)) return null
        String id=old.id.toString()
        boolean same=uiGestures().any { g -> (1..4).any { n ->
            mappedFunctionAt(rid,previousLayout,g,n as Integer,previousTarget)==id &&
                mappedFunctionAt(rid,layout,g,n as Integer,target)==id
        } }
        if (!same) return null
    }
    old
}
Map temporaryVisit(String rid) { (state.temporaryVisits ?: [:])[rid] ?: [:] }
void setTemporaryVisit(String rid,Map entry) {
    Map visits=state.temporaryVisits ?: [:]
    if (entry) visits[rid]=entry
    else visits.remove(rid)
    state.temporaryVisits=visits
}
String previousLayout(String rid) { (state.previousLayouts ?: [:])[rid]?.toString() }
void rememberPreviousLayout(String rid,String slot) {
    Map old=state.previousLayouts ?: [:]
    if (validLayout(rid,slot)) old[rid]=slot
    else old.remove(rid)
    state.previousLayouts=old
}

void changeSelection(String rid,String target,String layout,boolean restartTimer=true,boolean forceLoad=false,boolean automaticDevice=false,boolean blockFunction=false) {
    def raw=rawDevice(rid); if (!raw || !validLayout(rid,layout)) return
    if (target && !slotDevices(rid,target)) { raw.reportFunctionSelection('Device set unavailable.');return }
    String previousTarget=raw.currentValue('activeTargetId')?.toString() ?: ''
    String previousLayout=raw.currentValue('activeProfileSetId')?.toString()
    String oldId=raw.currentValue('activeProfileId')?.toString()
    def old=profileById(rid,oldId)
    target=target ?: ''
    boolean layoutChanged=previousLayout!=layout || forceLoad
    boolean deviceLocked=layoutDeviceLocked(rid,layout)
    String lockedSet=deviceLocked?layoutTarget(rid,layout):null
    if (deviceLocked && !lockedSet) {
        if (!layoutChanged) { raw.reportFunctionSelection('Locked layout device set unavailable. Load another layout.');return }
        target='';blockFunction=true
    } else if (deviceLocked && target!=lockedSet) {
        if (!layoutChanged || !automaticDevice) { raw.reportFunctionSelection('This layout is locked to '+targetLabel(rid,lockedSet)+'. Select another layout or use its assigned device set.');return }
        target=lockedSet
    }
    boolean locked=dialLocked(rid)
    if (!layoutChanged && previousTarget==target) {
        if (old && !old.availableForTarget()) refreshActive(rid)
        if (restartTimer) armTimeout(rid)
        return
    }
    def retained=(locked || blockFunction)?null:retainedFunction(rid,old,previousLayout,layout,previousTarget,target,layoutChanged)
    def chosen=retained ?: ((!blockFunction && layoutChanged)?eligibleDefault(rid,layout,target):null)
    // Only automatic layout defaults depend on a usable function. An explicit
    // device selection (alone or paired) remains an independent operation.
    if (!deviceLocked && automaticDevice && target!=previousTarget && (!chosen || !chosen.usesSharedTarget())) target=previousTarget
    boolean deviceChanged=previousTarget!=target
    if (layoutChanged) {
        if (previousLayout!=layout) rememberPreviousLayout(rid,previousLayout)
        setTemporaryVisit(rid,[:])
    }
    // Only the previously active profile can have a rotary burst to finish.
    // Other direct commands flush immediately; their stale pending key is
    // checked again before any scheduled output.
    if (old) finishProfile(old)
    raw.cancelModeTimeout()
    if (deviceChanged) raw.updateTargetSelection(target,target ? targetLabel(rid,target) : 'None')
    if (layoutChanged) raw.updateLayoutSelection(layout,profileSetLabel(rid,layout))
    if (deviceChanged) raw.requestSelectionRefresh()
    else raw.touchSelectionRefresh()
    if (locked && !chosen) publishSelection(rid,null,true,false,false,false)
    else if (chosen && chosen.availableForTarget()) {
        publishSelection(rid,chosen,false,false,false,false)
        chosen.onSelected()
        raw.reportFunctionSelection(retained?"Retained ${chosen.profileName()}":"Selected ${chosen.profileName()} (layout default)")
    } else {
        publishSelection(rid,null,false,false,true,false)
        raw.markIdle()
        raw.reportFunctionSelection('Select a function for the current devices and layout.')
    }
    rememberTimerPolicy(rid)
    if (restartTimer) armTimeout(rid)
}
void activateProfileSet(String rid,String slot) { changeSelection(rid,selectedTarget(rid),slot) }
void configureProfileSetSelection(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    String current=raw.currentValue('activeProfileSetId')?.toString()
    String configured=defaultProfileSet(rid)
    Map starts=state.startingLayouts ?: [:]
    boolean changed=starts.containsKey(rid) && starts[rid]!=configured
    starts[rid]=configured; state.startingLayouts=starts
    if (!validLayout(rid,current) || changed) selectLayout(rid,configured,true)
    else if (layoutDeviceLocked(rid,current) && layoutTarget(rid,current)!=selectedTarget(rid)) selectLayout(rid,current,true)
    publishProfileSet(rid,selectedProfileSet(rid))
    configureButtonDevices(rid)
}
String resolveProfileSet(String rid,String identifier) {
    if (identifier?.equalsIgnoreCase('Default buttons') || identifier?.equalsIgnoreCase('Global assignments') || identifier?.equalsIgnoreCase('Standard button assignments') || identifier?.equalsIgnoreCase('Main layout') || identifier?.equalsIgnoreCase('Main button layout')) return '__global__'
    Map opts=profileSetOptions(rid)
    if (opts.containsKey(identifier)) return identifier
    List found=opts.findAll { id,name -> name.equalsIgnoreCase(identifier ?: '') }.keySet().toList()
    found.size()==1 ? found[0].toString() : null
}
void selectProfileSetFromRaw(String dni,String identifier) {
    String rid=dialIdFromDni(dni); if (!rid || settings.enabled==false || state.maintenanceBusy==true) return
    String slot=resolveProfileSet(rid,identifier)
    if (slot) selectLayout(rid,slot)
    else log.warn 'HTDC: unknown or ambiguous profile set'
}

// Direct layout activation may apply its own device default. Explicit paired
// selection supplies both destinations in one operation, without recursion.
void selectLayout(String rid,String slot,boolean restartTimer=true) {
    if (!validLayout(rid,slot)) { rawDevice(rid)?.reportFunctionSelection('Button layout unavailable.'); return }
    String configured=settings["layoutTarget_${rid}_${slot}".toString()]?.toString()
    String target=layoutTarget(rid,slot)
    if (configured && configured!='__keep__' && !target) {
        // Load the requested layout, retaining the current device set, but
        // never select a function against an unintended device.
        changeSelection(rid,selectedTarget(rid),slot,false,true,false,true)
        rawDevice(rid)?.reportFunctionSelection('Layout default device set unavailable. Select a function.')
        if (restartTimer) armTimeout(rid)
        return
    }
    changeSelection(rid,target ?: selectedTarget(rid),slot,restartTimer,true,!!target)
}
void selectTemporaryLayout(String rid,String slot,Integer seconds,String explicitTarget=null) {
    String caller=selectedProfileSet(rid)
    if (!validLayout(rid,slot) || slot==caller) return
    if (explicitTarget!=null) {
        if (!validPair(rid,explicitTarget,slot)) return
        changeSelection(rid,explicitTarget,slot,false,true)
    } else selectLayout(rid,slot,false)
    if (selectedProfileSet(rid)!=slot) return
    setTemporaryVisit(rid,[layout:slot,caller:caller,seconds:Math.max(1,Math.min(86400,seconds ?: 15))])
    armTimeout(rid)
}
void selectTemporaryLayoutFromRaw(String dni,String identifier,Integer seconds) {
    String rid=dialIdFromDni(dni); if (!rid || settings.enabled==false || state.maintenanceBusy==true) return
    String slot=resolveProfileSet(rid,identifier)
    if (slot) selectTemporaryLayout(rid,slot,seconds)
}
void selectTemporaryPairFromRaw(String dni,String target,String layout,Integer seconds) {
    String rid=dialIdFromDni(dni); if (!rid || settings.enabled==false || state.maintenanceBusy==true) return
    String slot=resolveProfileSet(rid,layout); String set=resolveTarget(rid,target)
    if (slot && set) selectTemporaryLayout(rid,slot,seconds,set)
}
void returnPreviousLayout(String rid,boolean restartTimer=false) {
    String slot=previousLayout(rid)
    if (validLayout(rid,slot) && slot!=selectedProfileSet(rid)) selectLayout(rid,slot,restartTimer)
}

String resolveTarget(String rid,String identifier) {
    if (identifier && slotDevices(rid,identifier)) return identifier
    Map opts=targetOptions(rid)
    List matches=opts.findAll { id,name -> name.equalsIgnoreCase(identifier ?: '') }.keySet().toList()
    matches.size()==1 ? matches[0].toString() : null
}
void selectTarget(String rid,String identifier,String overrideProfileSet=null,boolean restartTimer=true) {
    long started=settings.debugLogging?now():0L
    String slot=resolveTarget(rid,identifier)
    if (!slot || (overrideProfileSet && !validPair(rid,slot,overrideProfileSet))) {
        rawDevice(rid)?.reportFunctionSelection('Device set or layout unavailable. Selection unchanged.')
        return
    }
    String next=overrideProfileSet ?: selectedProfileSet(rid)
    changeSelection(rid,slot,next,restartTimer,!!overrideProfileSet)
    if (settings.debugLogging) log.debug "HTDC device selection: ${now()-started} ms"
}
void selectTargetFromRaw(String dni,String identifier) {
    String rid=dialIdFromDni(dni); if (rid && settings.enabled!=false && state.maintenanceBusy!=true) selectTarget(rid,identifier)
}
void selectTargetAndLayoutFromRaw(String dni,String target,String layout) {
    String rid=dialIdFromDni(dni); if (!rid || settings.enabled==false || state.maintenanceBusy==true) return
    String set=resolveTarget(rid,target); String dest=resolveProfileSet(rid,layout)
    if (set && dest) selectTarget(rid,set,dest)
    else rawDevice(rid)?.reportFunctionSelection('Device set or layout unavailable. Selection unchanged.')
}
void configureTargetSubscriptions() {
    unsubscribe('dynamicTargetEvent')
    rebuildReferenceIndex()
    List devices=(state.dials ?: [:]).keySet().collectMany { rid -> targetSlots(rid.toString()).collectMany { slot -> slotDevices(rid.toString(),slot) } }.unique { it.id.toString() }
    devices.each { t ->
        try { subscribe(t,'dynamicTargetEvent') }
        catch (Exception ex) { log.warn "HTDC: could not subscribe to ${t.displayName}; synchronization on selection and rotation remains available." }
    }
}
void dynamicTargetEvent(evt) {
    if (settings.enabled==false || state.maintenanceBusy==true) return
    String id=evt.deviceId?.toString(); if (!id) return
    String attr=evt.name?.toString()
    if (!attr) return
    Map index=state.referenceIndex
    // An HPM code-only update may not have run initialize yet.
    if (index==null) { rebuildReferenceIndex();index=state.referenceIndex ?: [:] }
    List interested=((index[attr] ?: [])+(index['*'] ?: [])).unique()
    if (!interested) return
    (childApps ?: []).findAll { interested.contains(it.id.toString()) }.each { pr ->
        if (pr.profileEnabled()) pr.sharedReferenceEvent(id,attr)
    }
}
void finishProfile(pr) {
    if (pr) {
        try { pr.finishRotation() } catch (Exception ex) { log.warn "HTDC could not finish previous function: ${ex.message}" }
    }
}
void selectProfile(String rid, String identifier,boolean restartTimer=true) {
    def raw = rawDevice(rid); if (!raw || settings.enabled==false || state.maintenanceBusy==true) return
    raw.touchSelectionRefresh()
    long started=settings.debugLogging?now():0L
    def selected = profileById(rid,identifier)
    if (!selected) {
        List matches = profilesFor(rid).findAll { it.profileName().equalsIgnoreCase(identifier ?: '') }
        if (matches.size() == 1) selected = matches[0]
    }
    if (!selected) { log.warn "HTDC: unknown or ambiguous profile for dial ${rid}"; return }
    if (!selected.availableForTarget()) {
        String reason="${selected.profileName()} is unavailable for its output device set."
        raw.reportFunctionSelection(reason)
        log.warn "HTDC: ${reason}"
        // Rejected selection does not displace a still-compatible mode or unlock.
        return
    }
    def old = profileById(rid,raw.currentValue('activeProfileId')?.toString())
    if (old && old.id != selected.id) finishProfile(old)
    publishSelection(rid,selected,false,false,false,false)
    selected.onSelected()
    raw.reportFunctionSelection("Selected ${selected.profileName()}")
    if (restartTimer) armTimeout(rid)
    if (settings.debugLogging) log.debug "HTDC function selection: ${now()-started} ms"
}
void armTimeout(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    String slot=selectedProfileSet(rid)
    String action=layoutIdleAction(rid,slot)
    Map visit=temporaryVisit(rid)
    if ((state.dialPolicies ?: [:])[rid]?.layout!=slot || (state.dialPolicies ?: [:])[rid]?.visit!=visit)
        rememberTimerPolicy(rid)
    if (visit.layout==slot) raw.armModeTimeout(visit.seconds as Integer)
    else if (action=='__none__' || selectionPrefixes().containsKey(action)) raw.cancelModeTimeout()
    else raw.armModeTimeout(layoutIdleSeconds(rid,slot))
}
void lockDial(String rid) {
    def raw=rawDevice(rid); if (!raw) return
    finishProfile(activeProfile(rid))
    raw.cancelModeTimeout()
    publishSelection(rid,null,true,false,false,false)
    raw.markIdle()
    if (temporaryVisit(rid)) armTimeout(rid)
}
void executeSelectionAction(String rid,String action,String target=null,String layout=null,boolean restartTimer=true) {
    if (action=='__none__' || selectionPrefixes().containsKey(action)) return
    if (action=='__previous__') { returnPreviousLayout(rid,restartTimer); return }
    if (action=='__clear__') { lockDial(rid); return }
    if (action=='__pair__') {
        if (validPair(rid,target,layout)) selectTarget(rid,target,layout,restartTimer)
        else rawDevice(rid)?.reportFunctionSelection('Device set or layout unavailable. Selection unchanged.')
        return
    }
    if (action.startsWith('function:')) { selectProfile(rid,action.substring(9),restartTimer); return }
    if (action.startsWith('device:')) { selectTarget(rid,action.substring(7),null,restartTimer); return }
    if (action.startsWith('layout:')) { selectLayout(rid,action.substring(7),restartTimer); return }
    rawDevice(rid)?.reportFunctionSelection('Selection action unavailable.')
}
void modeTimeoutFromRaw(String dni) {
    String rid=dialIdFromDni(dni); if (!rid || settings.enabled==false || state.maintenanceBusy==true) return
    String slot=selectedProfileSet(rid)
    rawDevice(rid)?.cancelModeTimeout()
    Map visit=temporaryVisit(rid)
    if (visit.layout==slot) {
        setTemporaryVisit(rid,[:])
        if (validLayout(rid,visit.caller?.toString()) && visit.caller!=slot) selectLayout(rid,visit.caller.toString(),false)
        else rememberTimerPolicy(rid)
        return
    }
    // A lock can only be cleared by an explicit function selection.
    String action=layoutIdleAction(rid,slot)
    if (action=='__none__' || selectionPrefixes().containsKey(action)) return
    if (dialLocked(rid) && (action=='__compatible__' || action.startsWith('function:'))) return
    // One shot per inactivity period. Do not arm a destination layout's timer
    // from this automatic action, and never emit synthetic physical buttons.
    finishProfile(activeProfile(rid))
    if (layoutIdleAction(rid,slot)=='__compatible__') {
        def value=settings["idleCompatible_${rid}_${slot}".toString()]
        List ids=(value instanceof Collection ? value : (value ? [value] : [])).collect { it.toString() }
        selectCompatibleFunction(rid,ids,false)
        return
    }
    executeSelectionAction(rid,layoutIdleAction(rid,slot),settings["idleTarget_${rid}_${slot}".toString()]?.toString(),settings["idleLayout_${rid}_${slot}".toString()]?.toString(),false)
}
void selectFromRaw(String dni, String identifier) { String rid = dialIdFromDni(dni); if (rid && settings.enabled!=false) selectProfile(rid, identifier) }
void selectCompatibleFunction(String rid,List ids,boolean restartTimer=true) {
    List candidates = ids.collect { profileById(rid,it.toString()) }.findAll { it }.sort { it.id as Long }
    List available = candidates.findAll { it.availableForTarget() }
    if (available.size()>1) log.warn 'HTDC: multiple compatible functions; lowest profile ID wins.'
    if (available) selectProfile(rid,available[0].id.toString(),restartTimer)
    else if (candidates) selectProfile(rid,candidates[0].id.toString(),restartTimer)
    else if (ids) rawDevice(rid)?.reportFunctionSelection('Assigned functions unavailable.')
}
void legacyButtonInteraction(String rid,Integer number,String interaction,String mainOverride=null) {
    List targets=targetSlots(rid).findAll { targetButton(rid,it)==number && targetGesture(rid,it)==interaction && slotDevices(rid,it) }
    if (targets.size()>1) log.warn 'HTDC: duplicate device-set interaction; lowest target number wins.'
    List sets=profileSetSlots(rid).findAll { profileSetButton(rid,it)==number && profileSetGesture(rid,it)==interaction }
    if (sets.size()>1) log.warn 'HTDC: duplicate profile-set selection interaction; lowest set number wins.'
    String desired=sets ? sets[0].toString() : null
    if (targets) { selectTarget(rid,targets[0].toString(),desired); return }
    if (desired) { selectLayout(rid,desired); return }
    // Legacy mappings without navigation resolve in the starting layout.
    String activeSet=selectedProfileSet(rid)
    if (mainOverride && !desired && !targets) activeSet='__global__'
    String id=cellProfile(rid,activeSet,interaction,number)
    if (id=='__none__') return
    if (id!='0') {
        def mapped=profilesFor(rid).find { it.id.toString()==id }
        if (mapped) selectProfile(rid,id)
        else rawDevice(rid)?.reportFunctionSelection("Profile set mapping unavailable: #${id}")
        return
    }
    selectCompatibleFunction(rid,standardProfileIds(rid,interaction,number))
}
void buttonGestureFromRaw(String dni,Integer number,String gesture) {
    String rid=dialIdFromDni(dni); if (!rid || !(state.dials ?: [:]).containsKey(rid) || settings.enabled==false || state.maintenanceBusy==true || !(number in (1..4)) || !uiGestures().contains(gesture)) return
    String initialLayout=selectedProfileSet(rid)
    if (temporaryVisit(rid)) armTimeout(rid)
    String source=initialLayout
    String action=layoutAction(rid,source,gesture,number)
    boolean inherited=false
    if (source!='__global__' && action=='__main__') {
        source='__global__'
        action=layoutAction(rid,source,gesture,number)
        inherited=true
    }
    // Resolve one action. No automatic lookup in the newly loaded layout.
    if (action=='__none__' || action=='__main__' || selectionPrefixes().containsKey(action)) return
    if (action=='__legacy__') {
        legacyButtonInteraction(rid,number,gesture,inherited?'main':null)
        return
    }
    if (action=='__compatible__') {
        selectCompatibleFunction(rid,layoutCompatibleIds(rid,source,gesture,number))
        return
    }
    if (action.startsWith('temporary:')) {
        selectTemporaryLayout(rid,action.substring(10),temporarySeconds(rid,source,gesture,number)); return
    }
    if (action=='__temporaryPair__') {
        String target=pairTarget(rid,source,gesture,number);String destination=pairLayout(rid,source,gesture,number)
        if (validPair(rid,target,destination)) selectTemporaryLayout(rid,destination,temporarySeconds(rid,source,gesture,number),target)
        else rawDevice(rid)?.reportFunctionSelection('Device set or layout unavailable. Selection unchanged.')
        return
    }
    executeSelectionAction(rid,action,pairTarget(rid,source,gesture,number),pairLayout(rid,source,gesture,number))
}
void handleHueResource(Map r) {
    if (settings.enabled == false || state.maintenanceBusy==true) return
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
        raw.touchSelectionRefresh()
        raw.checkModeTimeout()
        raw.commitPendingTaps()
        // Recheck compatibility at input time as well as on selection, so a
        // changed device driver or edited target cannot leave an invalid mode active.
        String stored=raw.currentValue('activeProfileId')?.toString()
        if (stored in ['__locked__','__waiting__','__incompatible__']) { raw.reportIgnoredRotation(delta); return }
        def active=profileById(rid,stored)
        if (!active && (stored || profilesFor(rid))) {
            blockIncompatible(rid,'No active function. Select a compatible function.')
            raw.reportIgnoredRotation(delta); return
        }
        long started=settings.debugLogging?now():0L
        // rotate validates the current membership and capabilities once, and
        // returns false if the selected profile is no longer usable.
        if (active && !active.rotate(delta,duration,report.action.toString())) {
            blockIncompatible(rid,'Active function no longer has a compatible device set.')
            raw.reportIgnoredRotation(delta); return
        }
        if (active || temporaryVisit(rid)) armTimeout(rid)
        raw.reportRotation(delta,duration,report.action.toString())
        if (settings.debugLogging) log.debug "HTDC rotary processing: ${now()-started} ms"
    } else if (r.type == 'button') {
        Map b = (state.buttons ?: [:])[rid]; if (!b) return
        String event = (r.button?.button_report?.event ?: r.button?.last_event)?.toString()
        if (!event) return
        if (settings.debugLogging) log.debug "HTDC button ${b.number}: ${event}"
        rawDevice(b.dial.toString())?.reportButton(b.number as Integer, event)
    }
}

// Draft fields are controller settings, not active configuration objects.
// A wizard starts immediately and does not add a child or set until Create.
String draftKey(String rid,String kind,String field) { "draft_${kind}_${rid}_${field}".toString() }
void clearCreationResults(String rid,List kinds) {
    Map all=state.creationResults ?: [:]
    kinds.each { kind -> all.remove("${rid}:${kind}".toString()) }
    state.creationResults=all
}
Map creationResult(String rid,String kind) { (state.creationResults ?: [:])["${rid}:${kind}".toString()] ?: [:] }
void recordCreationResult(String rid,String kind,Map result) {
    Map all=state.creationResults ?: [:]
    all["${rid}:${kind}".toString()]=result;state.creationResults=all
}
void createdObjectLinks(String rid,String kind,Map result,String returnKind=null) {
    paragraph result.message
    if (result.child) {
        def child=allProfilesFor(rid).find { it.id.toString()==result.child && !it.cancelledDraft() }
        if (child) {
            href(name:'editCreatedProfile',url:"/installedapp/configure/${child.id}/mainPage",title:'Continue profile configuration')
            if (!child.hasCompletedSetup()) href(name:'cancelCreatedProfile',page:'cancelObjectPage',params:[rid:rid,kind:kind,child:child.id.toString()],title:'Cancel profile creation')
        } else paragraph 'This profile has been removed or cancelled.'
    }
    if (result.slot) {
        if (returnKind=='fixed') href(name:'resumeProfile',page:'createObjectPage',params:[rid:rid,kind:'fixed',selectedSet:result.slot],title:'Continue the fixed device profile')
        href(name:'editCreatedSet',page:kind=='target'?'deviceSetPage':'profileSetPage',params:[rid:rid,slot:result.slot],title:"Configure ${objectLabel(kind)}")
    }
}
void objectBack(String rid,String kind,String returnKind=null) {
    if (returnKind=='fixed') href(name:'returnProfile',page:'createObjectPage',params:[rid:rid,kind:'fixed'],title:'Back to unfinished fixed profile')
    else href(name:'backObjects',page:editorList(kind),params:[rid:rid],title:"Back to ${kind=='target'?'Device sets':kind=='profile'?'Button layouts':'Function profiles'}")
}
def createObjectPage(params=null) {
    params=pageContext('createObjectPage',params)
    String rid=uiRid(params); String kind=params?.kind?.toString()
    if (!rid || !(kind in ['target','profile','fixed','dynamic','virtual'])) return invalidEditor('createObjectPage')
    String returnKind=params?.returnKind?.toString()
    rememberListContext(rid,editorList(kind))
    if (kind=='fixed' && params.selectedSet) {
        if (targetOptions(rid).containsKey(params.selectedSet.toString()))
            app.updateSetting(draftKey(rid,kind,'set'),[type:'enum',value:params.selectedSet.toString()])
        Map routes=state.editorRoutes ?: [:]
        Map route=(routes.createObjectPage ?: [:]).findAll { key,value -> key!='selectedSet' }
        routes.createObjectPage=route;state.editorRoutes=routes
    }
    String k=draftKey(rid,kind,'')
    Map result=creationResult(rid,kind)
    String label=kind in ['target','profile']?objectLabel(kind):profileKindLabel(kind).toLowerCase()
    String backPage=returnKind=='fixed'?'resumeFixedPage':editorList(kind)
    dynamicPage(name:'createObjectPage',title:"Add ${label}",nextPage:backPage) {
        if (result) {
            section('Created') { createdObjectLinks(rid,kind,result,returnKind) }
            section { objectBack(rid,kind,returnKind) }
        } else {
            section('Name and type') {
                input name:(k+'name'),type:'text',title:'Name',required:false,submitOnChange:true
                if (kind in ['fixed','dynamic','virtual']) {
                    paragraph profileTypeHelp(kind)
                    input name:(k+'mode'),type:'enum',title:'Function type',options:functionTypesFor(kind),required:false,submitOnChange:true
                }
            }
            if (kind=='target') section('Devices and synchronization') {
                deviceMembershipInput(k+'devices')
                List devices=selectedDevicesFor(k+'devices')
                if (devices) input name:(k+'ref'),type:'enum',title:'Synchronization reference',options:['__auto__':'Automatic']+devices.collectEntries { [(it.id.toString()):it.displayName] },defaultValue:'__auto__',required:false,submitOnChange:true
            }
            if (kind=='fixed') section('Device set') {
                if (targetOptions(rid)) input name:(k+'set'),type:'enum',title:'Fixed device set',options:targetOptions(rid),required:false,submitOnChange:true
                href(name:'createSetFirst',page:'createObjectPage',params:[rid:rid,kind:'target',returnKind:'fixed'],title:'Create a device set',description:'Return here to finish the profile.')
            }
            if (kind=='profile') section('Next step') { paragraph 'After naming the layout, assign its buttons and optional defaults.' }
            section {
                input "create_${kind}_${rid}_new",'button',title:'Create and continue',submitOnChange:true
                href(name:'cancelNew',page:'cancelObjectPage',params:[rid:rid,kind:kind,returnKind:returnKind ?: ''],title:'Cancel without creating')
                if (state.configNotice) paragraph state.configNotice
            }
            section { objectBack(rid,kind,returnKind) }
        }
    }
}
def resumeFixedPage(params=null) {
    String rid=uiRid(params)
    if (!rid) return invalidEditor('resumeFixedPage')
    dynamicPage(name:'resumeFixedPage',title:'Continue fixed device profile',nextPage:'functionsPage') {
        section {
            Map done=creationResult(rid,'target')
            href(name:'resume',page:'createObjectPage',params:[rid:rid,kind:'fixed',selectedSet:done.slot ?: ''],title:'Continue profile setup')
            href(name:'cancel',page:'cancelObjectPage',params:[rid:rid,kind:'fixed'],title:'Cancel profile setup')
            objectBack(rid,'fixed')
        }
    }
}
Map duplicateChoices(String rid,String kind) {
    if (kind=='target') return targetSlots(rid).collectEntries { [(it):targetLabel(rid,it)] }
    if (kind=='profile') return profileSetOptions(rid)
    allProfilesFor(rid).findAll { it.canDuplicate() }.collectEntries { [(it.id.toString()):profileOption(it)] }
}
String duplicationKey(String rid,String kind,String suffix) { "duplicate${suffix}_${rid}_${kind}".toString() }
void clearDuplicateDraft(String rid,String kind) {
    app.removeSetting(duplicationKey(rid,kind,'Choice'));app.removeSetting(duplicationKey(rid,kind,'Name'))
}
def duplicateObjectPage(params=null) {
    params=pageContext('duplicateObjectPage',params)
    String rid=uiRid(params);String kind=params.kind?.toString()
    if (!rid || !(kind in ['target','profile','function'])) return invalidEditor('duplicateObjectPage')
    rememberListContext(rid,editorList(kind))
    String key=duplicationKey(rid,kind,'Choice')
    Map choices=duplicateChoices(rid,kind)
    String preselected=params.source?.toString()
    String chosen=settings[key]?.toString()
    if (!chosen && choices.containsKey(preselected)) chosen=preselected
    String nameKey=duplicationKey(rid,kind,'Name')
    Map result=creationResult(rid,'duplicate:'+kind)
    dynamicPage(name:'duplicateObjectPage',title:"Duplicate ${objectLabel(kind)}",nextPage:editorList(kind)) {
        if (result) section('Copied') { createdObjectLinks(rid,kind,result) }
        else section('Select the original') {
            input key,'enum',title:"${objectLabel(kind).capitalize()} to duplicate",options:choices,defaultValue:chosen,required:false,submitOnChange:true
            String suggested=chosen?(kind=='function'?allProfilesFor(rid).find { it.id.toString()==chosen }?.profileName():setLabel(rid,kind,chosen))+' (copy)':''
            input nameKey,'text',title:'Name of copy (optional)',defaultValue:suggested,required:false,submitOnChange:true
            if (kind=='target') paragraph 'Copies device membership and synchronization reference. Edit the new set independently.'
            if (kind=='profile') paragraph 'Copies button assignments, device and function defaults, retention, lock and inactivity settings.'
            input "duplicateObject_${kind}_${rid}",'button',title:'Create copy',submitOnChange:true
            href(name:'cancelCopy',page:'cancelObjectPage',params:[rid:rid,kind:kind,duplicate:'true'],title:'Cancel duplication')
            if (state.configNotice) paragraph state.configNotice
        }
        section { objectBack(rid,kind) }
    }
}
void duplicateObject(String rid,String kind) {
    if (creationResult(rid,'duplicate:'+kind)) return
    String source=settings[duplicationKey(rid,kind,'Choice')]?.toString()
    Map route=(state.editorRoutes ?: [:]).duplicateObjectPage ?: [:]
    if (!source && route.rid==rid && route.kind==kind) source=route.source
    if (!duplicateChoices(rid,kind).containsKey(source)) { state.configNotice='Select the original to duplicate.';return }
    String originalName=kind=='function'?allProfilesFor(rid).find { it.id.toString()==source }?.profileName():setLabel(rid,kind,source)
    String actualKind=kind=='function'?allProfilesFor(rid).find { it.id.toString()==source }?.profileKind():kind
    String wanted=settings[duplicationKey(rid,kind,'Name')]?.toString()?.trim()
    String name=uniqueObjectName(rid,actualKind,wanted ?: originalName+' (copy)')
    Map result=[:]
    try {
        if (kind=='function') {
            def original=allProfilesFor(rid).find { it.id.toString()==source }
            def copy=addChildApp('imdrewsf','Hue Tap Dial Function',name)
            try {
                copy.prepareNewProfile(rid,actualKind,name)
                String note=copy.importDuplicate(original.duplicateConfiguration(),name)
                result=[child:copy.id.toString(),message:"Created ${name}. ${note}".toString()]
            } catch(Exception ex) { if (copy) deleteChildApp(copy.id as Long); throw ex }
        } else {
            String slot=allocateConfiguredSet(rid,kind)
            if (!slot) return
            try {
                if (kind=='target') {
                    app.updateSetting("targetName_${rid}_${slot}".toString(),[type:'text',value:name])
                    List ids=memberIds(rid,source)
                    if (slotDevices(rid,source).collect { it.id.toString() }.toSet()!=ids.toSet()) throw new IllegalStateException('Review unavailable members in the original device set before copying.')
                    rememberSetMembers(rid,slot,ids)
                    setReference(rid,slot,targetReferenceId(rid,source) ?: '__auto__')
                } else {
                    copyLayoutSettings(rid,source,rid,slot,[:],[:])
                    app.updateSetting("profileSetName_${rid}_${slot}".toString(),[type:'text',value:name])
                    configureButtonDevices(rid)
                }
                result=[slot:slot,message:"Created ${name}".toString()]
            } catch(Exception ex) { removeConfiguredSet(rid,kind,slot);throw ex }
        }
        recordCreationResult(rid,'duplicate:'+kind,result)
        app.removeSetting(duplicationKey(rid,kind,'Choice'));app.removeSetting(duplicationKey(rid,kind,'Name'))
        state.configNotice=null
    } catch(Exception ex) { state.configNotice='Could not complete duplication: '+ex.message;log.warn state.configNotice }
}
def cancelObjectPage(params=null) {
    params=pageContext('cancelObjectPage',params)
    String rid=uiRid(params);String kind=params.kind?.toString()
    if (!rid || !(kind in ['target','profile','fixed','dynamic','virtual','function'])) return invalidEditor('cancelObjectPage')
    String child=params.child?.toString()
    if (child) {
        def draft=allProfilesFor(rid).find { it.id.toString()==child && !it.hasCompletedSetup() }
        if (draft && !removeFunctionProfile(rid,child)) return dynamicPage(name:'cancelObjectPage',title:'Unable to cancel draft',nextPage:'functionsPage') { section { paragraph state.profileNotice;objectBack(rid,kind) } }
    }
    if (params.duplicate=='true') {
        app.removeSetting(duplicationKey(rid,kind,'Choice'));app.removeSetting(duplicationKey(rid,kind,'Name'))
        clearCreationResults(rid,['duplicate:'+kind])
    } else clearObjectDraft(rid,kind)
    String returnKind=params.returnKind
    rememberListContext(rid,editorList(kind))
    dynamicPage(name:'cancelObjectPage',title:'Creation cancelled',nextPage:returnKind=='fixed'?'resumeFixedPage':editorList(kind)) {
        section { paragraph 'No new configuration was saved, except any objects already created.';objectBack(rid,kind,returnKind) }
    }
}
def removeProfilePage(params=null) {
    params=pageContext('removeProfilePage',params);String rid=uiRid(params)
    if (!rid) return invalidEditor('removeProfilePage')
    rememberListContext(rid,'functionsPage')
    Map options=allProfilesFor(rid).collectEntries { [(it.id.toString()):profileOption(it)] }
    dynamicPage(name:'removeProfilePage',title:'Delete a function profile',nextPage:'functionsPage') {
        section('Select the profile') {
            if (options) {
                input "removeProfileChoice_${rid}",'enum',title:'Function profile or unfinished draft',options:options,required:false,submitOnChange:true
                paragraph 'Deletes this profile and its companion virtual device. Existing button assignments and rules referencing it will need review.'
                input "removeFunction_${rid}",'button',title:'Confirm deletion',submitOnChange:true
            } else paragraph 'No function profiles remain.'
            if (state.profileNotice) paragraph state.profileNotice
            href(name:'backProfiles',page:'functionsPage',params:[rid:rid],title:'Back to Function profiles')
        }
    }
}
boolean removeFunctionProfile(String rid,String id) {
    def pr=allProfilesFor(rid).find { it.id.toString()==id }
    if (!pr) return false
    try {
        pr.discardPendingRotation();removeProfileDeviceFor(rid,pr.dni());deleteChildApp(pr.id as Long)
        state.profileNotice='Profile deleted.'
        refreshActive(rid)
        return true
    } catch(Exception ex) { state.profileNotice='Could not delete profile: '+ex.message;return false }
}
void cleanupCancelledProfiles(String rid) {
    allProfilesFor(rid).findAll { it.cancelledDraft() }.each { removeFunctionProfile(rid,it.id.toString()) }
}
String profileTypeHelp(String kind) {
    [fixed:'Fixed profiles use their own device set. Scene selection and universal device control are available. Raw relative rotation and generic numeric value require virtual profiles.',
     dynamic:'Dynamic profiles use the selected dynamic device set. Scene selection requires a fixed device or virtual profile. Raw relative rotation and generic numeric value require virtual profiles.',
     virtual:'Virtual profiles report values or movement for automations. Universal device control requires a fixed or dynamic device profile.'][kind] ?: ''
}
Map functionTypesFor(String kind) {
    Map all=[brightness:'Dimmer (brightness)',hue:'Color wheel (hue)',saturation:'Saturation',ct:'Color temperature',volume:'Volume',blinds:'Blinds / shade position',fan:'Fan speed',heat:'Heating setpoint',cool:'Cooling setpoint',scene:'Scene selection',generic:'Generic numeric value',relative:'Raw relative rotation',universal:'Universal device control']
    all.findAll { id,name -> kind=='fixed'?!(id in ['generic','relative']):kind=='dynamic'?!(id in ['scene','generic','relative']):id!='universal' }
}
void clearObjectDraft(String rid,String kind) {
    String k=draftKey(rid,kind,'')
    settings.keySet().findAll { it.toString().startsWith(k) }.toList().each { app.removeSetting(it.toString()) }
    Map results=state.creationResults ?: [:];results.remove("${rid}:${kind}".toString());state.creationResults=results
}
String uniqueObjectName(String rid,String kind,String base) {
    List names=kind=='target'?targetSlots(rid).collect { targetLabel(rid,it) }:kind=='profile'?profileSetOptions(rid).values().toList():allProfilesFor(rid).collect { it.profileName() }
    names=names.collect { it.toString().toLowerCase() };String name=base;int i=2
    while (names.contains(name.toLowerCase())) { name="${base} ${i++}".toString() }
    name
}
void createObject(String rid,String kind,String source) {
    if (!(state.dials ?: [:]).containsKey(rid) || source!='new') return
    if (creationResult(rid,kind)) return
    String k=draftKey(rid,kind,'')
    String name=settings[k+'name']?.toString()?.trim()
    if (!name) { state.configNotice='Enter a name.';return }
    name=uniqueObjectName(rid,kind,name)
    Map result=[:]
    if (kind=='target' || kind=='profile') {
        List ids=selectedDevicesFor(k+'devices').collect { it.id.toString() }
        if (kind=='target' && !ids) { state.configNotice='Choose at least one device for this set.';return }
        String slot=allocateConfiguredSet(rid,kind)
        if (!slot) return
        try {
            if (kind=='target') {
                app.updateSetting("targetName_${rid}_${slot}".toString(),[type:'text',value:name])
                rememberSetMembers(rid,slot,ids)
                String ref=settings[k+'ref']?.toString()
                setReference(rid,slot,ids.contains(ref)?ref:'__auto__')
            } else app.updateSetting("profileSetName_${rid}_${slot}".toString(),[type:'text',value:name])
            result=[slot:slot,message:"Created ${name}".toString()]
        } catch(Exception ex) { removeConfiguredSet(rid,kind,slot);state.configNotice='Could not create set: '+ex.message;return }
    } else if (kind in ['fixed','dynamic','virtual']) {
        String mode=settings[k+'mode']?.toString()
        String set=settings[k+'set']?.toString()
        if (!functionTypesFor(kind).containsKey(mode) || (kind=='fixed' && !targetOptions(rid).containsKey(set))) { state.configNotice='Choose a function and, for fixed profiles, a device set.';return }
        def child
        try {
            child=addChildApp('imdrewsf','Hue Tap Dial Function',name)
            child.prepareNewProfile(rid,kind,name)
            child.prepareFunction(mode,set,defaultsFor(mode))
            result=[child:child.id.toString(),message:"Created ${name}. Continue to its function settings.".toString()]
        } catch(Exception ex) { if (child) try { deleteChildApp(child.id as Long) } catch(Exception ignored) {};state.configNotice='Could not prepare the profile: '+ex.message;return }
    }
    if (!result) return
    clearObjectDraft(rid,kind)
    recordCreationResult(rid,kind,result)
    state.configNotice=null
}
// Copy only configuration, never live state, timers or device identity.
String remapId(String id,Map map,boolean across) { across ? map[id]?.toString() : id }
String remapAction(String action,Map targets,Map layouts,Map profiles,boolean across) {
    if (!across || !action) return action
    Map maps=['function:':profiles,'device:':targets,'layout:':layouts,'temporary:':layouts]
    String prefix=maps.keySet().find { action.startsWith(it) }
    if (!prefix) return action
    String dest=remapId(action.substring(prefix.length()),maps[prefix],true)
    dest ? prefix+dest : '__none__'
}
void copyPref(String src,String dst,String type,Closure transform=null) {
    def value=settings[src]
    if (value==null) return
    if (transform) value=transform(value)
    if (value!=null) app.updateSetting(dst,[type:type,value:value])
}
void copyLayoutSettings(String rid,String from,String destRid,String to,Map targets,Map layouts,Map profiles=[:]) {
    boolean across=rid!=destRid
    String a="${rid}_${from}", b="${destRid}_${to}"
    ['retainDevice','retainLayout','layoutLockDevice','layoutButtonDevice'].each { key -> copyPref("${key}_${a}","${key}_${b}",'bool') }
    copyPref("layoutTarget_${a}","layoutTarget_${b}",'enum',{ v -> v=='__keep__'?v:(remapId(v.toString(),targets,across) ?: '__keep__') })
    copyPref("layoutLoadFunction_${a}","layoutLoadFunction_${b}",'enum',{ v -> remapId(v.toString(),profiles,across) ?: '__none__' })
    String copiedIdle=remapAction(layoutIdleAction(rid,from),targets,layouts,profiles,across)
    app.removeSetting(idleTypeKey(destRid,to))
    selectionPrefixes().keySet().each { kind -> app.removeSetting(selectionDestinationKey(idleDestinationStem(destRid,to),kind)) }
    app.updateSetting("layoutIdleAction_${b}".toString(),[type:'enum',value:copiedIdle])
    copyPref("layoutIdleSeconds_${a}","layoutIdleSeconds_${b}",'number')
    copyPref("idleTarget_${a}","idleTarget_${b}",'enum',{ v -> remapId(v.toString(),targets,across) })
    copyPref("idleLayout_${a}","idleLayout_${b}",'enum',{ v -> remapId(v.toString(),layouts,across) })
    copyPref("idleCompatible_${a}","idleCompatible_${b}",'enum',{ v -> (v instanceof Collection?v:[v]).collect { remapId(it.toString(),profiles,across) }.findAll { it } })
    uiGestures().each { g -> (1..4).each { n ->
        String action=layoutAction(rid,from,g,n as Integer)
        List ids=layoutCompatibleIds(rid,from,g,n as Integer)
        String pairT=pairTarget(rid,from,g,n as Integer);String pairL=pairLayout(rid,from,g,n as Integer)
        // Normalize any legacy assignment to one explicit selection.
        if (action=='__legacy__') {
            List ts=targetSlots(rid).findAll { targetButton(rid,it)==n && targetGesture(rid,it)==g && slotDevices(rid,it) }
            List ls=profileSetSlots(rid).findAll { profileSetButton(rid,it)==n && profileSetGesture(rid,it)==g }
            if (ts && ls) { action='__pair__';pairT=ts[0];pairL=ls[0] }
            else if (ts) action='device:'+ts[0]
            else if (ls) action='layout:'+ls[0]
            else {
                ids=mappedIdsAt(rid,from,g,n as Integer)
                action=ids.size()==1?'function:'+ids[0]:ids?'__compatible__':'__none__'
            }
        }
        if (from=='__global__' && to!='__global__' && action=='__main__') action='__none__'
        app.removeSetting(actionTypeKey(destRid,to,g,n as Integer))
        selectionPrefixes().keySet().each { kind -> app.removeSetting(selectionDestinationKey(actionDestinationStem(destRid,to,g,n as Integer),kind)) }
        app.updateSetting(layoutActionKey(destRid,to,g,n as Integer),[type:'enum',value:remapAction(action,targets,layouts,profiles,across)])
        List mapped=ids.collect { remapId(it,profiles,across) }.findAll { it }
        if (mapped) app.updateSetting(layoutCompatibleKey(destRid,to,g,n as Integer),[type:'enum',value:mapped])
        String t=remapId(pairT,targets,across);String l=remapId(pairL,layouts,across)
        if (t) app.updateSetting(pairTargetKey(destRid,to,g,n as Integer),[type:'enum',value:t])
        if (l) app.updateSetting(pairLayoutKey(destRid,to,g,n as Integer),[type:'enum',value:l])
        if (action.startsWith('temporary:') || action in ['__temporary__','__temporaryPair__']) app.updateSetting("temporarySeconds_${destRid}_${to}_${g}_${n}".toString(),[type:'number',value:temporarySeconds(rid,from,g,n as Integer)])
    } }
}
boolean emptyDial(String rid) {
    !allProfilesFor(rid) && !targetSlots(rid) && !profileSetSlots(rid) &&
      !(settings["layoutLoadFunction_${rid}___global__".toString()] && settings["layoutLoadFunction_${rid}___global__".toString()]!='__none__') &&
      layoutIdleAction(rid,'__global__')=='__none__' &&
      !uiGestures().any { g -> (1..4).any { n -> !(layoutAction(rid,'__global__',g,n as Integer) in ['__none__','__main__']) } }
}
def copyDialPage(params=null) {
    params=pageContext('copyDialPage',params)
    String rid=uiRid(params);if (!rid) return invalidEditor('copyDialPage')
    Map choices=dialOptions().findAll { id,name -> id!=rid && emptyDial(id.toString()) }
    dynamicPage(name:'copyDialPage',title:"Duplicate ${dialName(rid)}",nextPage:'dialPage') {
        section('Destination Tap Dial') {
            paragraph 'Copies device sets, profiles, Default buttons, additional layouts and preferences. The destination must be empty. Live values, timers and virtual device identities are not copied.'
            if (choices) {
                input "dialCopyDestination_${rid}",'enum',title:'Empty Tap Dial',options:choices,required:false,submitOnChange:true
                input "copyDial_${rid}",'button',title:'Duplicate configuration',submitOnChange:true
            } else paragraph 'No empty Tap Dial is available.'
            if (state.configNotice) paragraph state.configNotice
        }
        section { backToDial(rid) }
    }
}
void copyDialConfiguration(String rid) {
    String dest=settings["dialCopyDestination_${rid}".toString()]?.toString()
    if (!dest || dest==rid || !(state.dials ?: [:]).containsKey(dest) || !emptyDial(dest)) { state.configNotice='Choose an empty destination dial.';return }
    Map targets=[:];Map layouts=['__global__':'__global__'];Map profiles=[:];List copies=[];List failed=[]
    try {
        targetSlots(rid).each { slot ->
            String created=allocateConfiguredSet(dest,'target');if (!created) throw new IllegalStateException('Device set limit reached')
            targets[slot]=created
            app.updateSetting("targetName_${dest}_${created}".toString(),[type:'text',value:targetLabel(rid,slot)])
            List ids=memberIds(rid,slot)
            if (slotDevices(rid,slot).collect { it.id.toString() }.toSet()!=ids.toSet()) throw new IllegalStateException('Review unavailable members in the original device set before copying.')
            rememberSetMembers(dest,created,ids)
            setReference(dest,created,targetReferenceId(rid,slot) ?: '__auto__')
        }
        profileSetSlots(rid).each { slot ->
            String created=allocateConfiguredSet(dest,'profile');if (!created) throw new IllegalStateException('Layout limit reached')
            layouts[slot]=created
            app.updateSetting("profileSetName_${dest}_${created}".toString(),[type:'text',value:profileSetLabel(rid,slot)])
        }
        allProfilesFor(rid).findAll { it.canDuplicate() }.each { pr ->
            Map config=pr.duplicateConfiguration();config.dial=[type:'enum',value:dest]
            if (config.fixedDeviceSet) {
                String mapped=targets[config.fixedDeviceSet.value.toString()]
                config.remove('fixedDeviceSet')
                if (mapped) config.fixedDeviceSet=[type:'enum',value:mapped]
            }
            def copy=addChildApp('imdrewsf','Hue Tap Dial Function',pr.profileName())
            copy.prepareNewProfile(dest,pr.profileKind(),pr.profileName())
            copy.importDuplicate(config,pr.profileName())
            profiles[pr.id.toString()]=copy.id.toString()
            copies << [child:copy,enabled:pr.profileEnabled()]
        }
        layouts.each { from,to -> copyLayoutSettings(rid,from.toString(),dest,to.toString(),targets,layouts,profiles) }
        copyPref("doubleMs_${rid}","doubleMs_${dest}",'number')
        copyPref("primaryButtonReporting_${rid}","primaryButtonReporting_${dest}",'enum')
        copyPref("defaultProfileSet_${rid}","defaultProfileSet_${dest}",'enum',{ v -> layouts[v.toString()] ?: '__global__' })
        copies.each { entry -> if (!entry.child.finalizeDialCopy(entry.enabled as Boolean)) failed << entry.child.profileName() }
        configureTargetSelection(dest);configureProfileSetSelection(dest);configureDial(dest);configureTargetSubscriptions()
        state.configNotice="Copied configuration to ${dialName(dest)}."+(failed?" Review these unconfigured/paused profiles: ${failed.join(', ')}.":'')
    } catch(Exception ex) {
        // Some copied objects may exist. Preserve the source and the
        // destination's prior dial preferences; do not silently reset either.
        state.configNotice="Copy interrupted: ${ex.message}. Review or reset only the destination dial before retrying."
        log.warn state.configNotice
    }
}
// Controller maintenance. Never revoke the Hue application key or remove physical devices.
def maintenancePage(params=null) {
    params=pageContext('maintenancePage',params)
    String rid=params?.rid?.toString()
    boolean one=rid && (state.dials ?: [:]).containsKey(rid)
    if (rid && !one) return dynamicPage(name:'maintenancePage',title:'Tap Dial removed',nextPage:'mainPage') {
        section { paragraph(state.configNotice ?: 'This dial is no longer configured.');href(name:'backController',page:'mainPage',title:'Back to controller') }
    }
    dynamicPage(name:'maintenancePage',title:one?"Remove ${dialName(rid)}?":'Reset controller configuration?',nextPage:one?'dialPage':'mainPage') {
        section('Confirm destructive change') {
            paragraph one?'Deletes this dial’s function profiles, companion devices, device sets, layouts and Rotary Input device from HTDC. It remains paired to Hue and is excluded from discovery until restored.':'Deletes all function profiles, companion devices, device sets and button layouts. Hue authorization, bridge settings, discovered dials and Rotary Input devices are retained.'
            paragraph 'Hubitat rules referencing removed virtual devices may need to be revised. This does not remove physical devices from Hubitat or Hue.'
            String actionKey=one?"deleteDial_${rid}":'resetAllConfig'
            input actionKey,'button',title:one?'Confirm remove this Tap Dial':'Confirm reset configuration',submitOnChange:true
            if (state.configNotice) paragraph state.configNotice
        }
        section { href(name:'maintenanceBack',page:one?'dialPage':'mainPage',params:one?[rid:rid]:[:],title:one?'Back to dial':'Back to controller') }
    }
}
void clearDialPreferences(String rid) {
    List prefixes=['targetCount','targetName','targetPicker','targetReference','targetMembers','setDevices','targetProfileSet','targetButton','targetGesture','profileSetCount','profileSetName','profileSetButton','profileSetGesture','profileSetMapCount','profileSetMapButton','profileSetMapGesture','profileSetMapProfile','profileSetCell','standardCell','layoutAction','actionType','actionDestination','idleActionType','idleDestination','layoutCompatible','layoutTarget','layoutLockDevice','layoutLoadFunction','retainDevice','retainLayout','layoutIdleAction','layoutIdleSeconds','idleTarget','idleLayout','idleCompatible','pairTarget','pairLayout','temporarySeconds','defaultTarget','defaultProfileSet','doubleMs','layoutButtonDevice','primaryButtonReporting','uiPreviewSet','setupStyle','duplicateSource','dialCopyDestination','duplicateChoice','duplicateName','removeProfileChoice']
    settings.keySet().collect { it.toString() }.findAll { key -> prefixes.any { pp -> key==pp+'_'+rid || key.startsWith(pp+'_'+rid+'_') } || ['fixed','dynamic','virtual','target','profile'].any { kind -> key.startsWith(draftKey(rid,kind,'')) } }.each { app.removeSetting(it) }
    Map records=state.configuredSets ?: [:]
    ['target','profile'].each { kind ->
        String key=configSlotKey(rid,kind);Map old=records[key] ?: [:]
        int next=Math.max(17,(old.next ?: 17) as Integer)
        records[key]=[slots:[],next:next]
    }
    state.configuredSets=records
    state.nativeDeviceSets=(state.nativeDeviceSets ?: []).findAll { !it.toString().startsWith('setDevices_'+rid+'_') }
    state.deviceSetMigrationFailures=(state.deviceSetMigrationFailures ?: []).findAll { !it.toString().startsWith('setDevices_'+rid+'_') }
    Map members=state.deviceMembership ?: [:];members.keySet().findAll { it.toString().startsWith('targetMembers_'+rid+'_') }.toList().each { members.remove(it) };state.deviceMembership=members
    Map refs=state.deviceReferenceDefaults ?: [:];refs.keySet().findAll { it.toString().startsWith('targetReference_'+rid+'_') }.toList().each { refs.remove(it) };state.deviceReferenceDefaults=refs
    cleanupLegacyDeviceSelections()
    state.buttonLayoutPresets=(state.buttonLayoutPresets ?: []).findAll { !it.toString().startsWith(rid+':') }
    state.newIsolatedProfileSets=(state.newIsolatedProfileSets ?: []).findAll { !it.toString().startsWith(rid+':') }
    state.legacySensorTargetKeys=(state.legacySensorTargetKeys ?: []).findAll { !it.toString().startsWith(rid+'_') }
    Map starts=state.startingLayouts ?: [:]; starts.remove(rid);state.startingLayouts=starts
    Map policies=state.dialPolicies ?: [:];policies.remove(rid);state.dialPolicies=policies
    Map shortcuts=state.legacyShortcutIndex ?: [:];shortcuts.remove(rid);state.legacyShortcutIndex=shortcuts
    Map results=state.creationResults ?: [:];results.keySet().findAll { it.toString().startsWith(rid+':') }.toList().each { results.remove(it) };state.creationResults=results
    setTemporaryVisit(rid,[:]);rememberPreviousLayout(rid,null)
}
boolean removeDialConfiguration(String rid,boolean removeRaw) {
    if (!(state.dials ?: [:]).containsKey(rid)) return false
    state.maintenanceBusy=true
    def raw=rawDevice(rid)
    try {
        raw?.cancelModeTimeout()
        allProfilesFor(rid).each { pr -> pr.discardPendingRotation();removeProfileDeviceFor(rid,pr.dni());deleteChildApp(pr.id) }
        raw?.syncLayoutChildren([:],'','always')
        if (removeRaw && raw) deleteChildDevice(prefix()+rid)
        clearDialPreferences(rid)
        if (removeRaw) {
            Map dials=state.dials ?: [:];dials.remove(rid);state.dials=dials
            state.buttons=(state.buttons ?: [:]).findAll { id,entry -> entry.dial!=rid }
            state.excludedDials=((state.excludedDials ?: [])+[rid]).unique()
        } else raw?.resetControllerState()
        configureTargetSubscriptions()
        state.configNotice=removeRaw?'Tap Dial removed. Hue authorization retained.':'Dial configuration cleared.'
        return true
    } catch(Exception ex) {
        state.configNotice="Removal incomplete: ${ex.message}. Remove dependencies in other apps if necessary and retry."
        log.warn state.configNotice
        return false
    } finally { state.maintenanceBusy=false }
}
void resetControllerConfiguration() {
    List failures=[]
    (state.dials ?: [:]).keySet().toList().each { rid -> if (!removeDialConfiguration(rid.toString(),false)) failures << rid }
    if (!failures) {
        (childApps ?: []).toList().each { pr -> try { pr.discardPendingRotation();deleteChildApp(pr.id) } catch(Exception ex) { failures << pr.id.toString() } }
        state.functionDefaults=[:]
        settings.keySet().findAll { !(it.toString() in ['bridgeHost','enabled','debugLogging']) }.toList().each { app.removeSetting(it.toString()) }
        state.excludedDials=[]
        state.temporaryVisits=[:];state.previousLayouts=[:];state.creationResults=[:];state.deviceMembership=[:];state.deviceReferenceDefaults=[:];state.nativeDeviceSets=[];state.deviceSetMigrationFailures=[];state.editorRoutes=[:]
    }
    state.configNotice=failures?'Reset incomplete. Review dependent apps and retry.':'Configuration reset. Hue Bridge authorization retained.'
    if (!failures) initialize()
}
// Controller-level starting defaults. Persist each type independently and
// snapshot them in a new child; existing profiles never track later edits.
Map defaultsSchema() { [minValue:'decimal',maxValue:'decimal',increment:'decimal',sensitivity:'decimal',acceleration:'bool',fastThreshold:'decimal',fastMultiplier:'decimal',wrap:'bool',reverse:'bool',syncTarget:'bool',timing:'enum',intervalMs:'number',idleMs:'number'] }
Map defaultsFor(String mode) {
    Map legacy=(state.functionDefaults ?: [:])[mode] ?: [:]
    Map values=[:]
    builtinDefaults(mode).each { key,original ->
        def value=settings["defaultEdit_${mode}_${key}".toString()]
        if (value==null) value=legacy[key]?.value
        if (value!=null) values[key.toString()]=[type:defaultsSchema()[key],value:value]
    }
    values
}
Map builtinDefaults(String mode) {
    boolean c=location.temperatureScale=='C'
    Map v=[minValue:0,maxValue:100,increment:1,sensitivity:0.5,acceleration:false,fastThreshold:60,fastMultiplier:3,wrap:mode in ['hue','scene'],reverse:false,syncTarget:true,timing:mode in ['scene','blinds']?'final':'live',intervalMs:250,idleMs:700]
    if (mode=='ct') v.putAll([minValue:2200,maxValue:6500,increment:50,sensitivity:20])
    if (mode=='heat') v.putAll([minValue:c?15:60,maxValue:c?27:80,increment:c?0.5:1,sensitivity:0.1])
    if (mode=='cool') v.putAll([minValue:c?18:65,maxValue:c?30:85,increment:c?0.5:1,sensitivity:0.1])
    if (mode in ['scene','fan']) v.sensitivity=0.1
    if (mode in ['scene','fan','universal','relative']) ['minValue','maxValue','increment'].each { v.remove(it) }
    if (mode=='relative') v=[reverse:false]
    if (mode=='universal') v.remove('sensitivity') // command-specific scale
    v
}
def defaultsPage() {
    String mode=settings.defaultEditMode?.toString() ?: 'brightness'
    Map choices=functionTypesFor('fixed')+functionTypesFor('virtual')
    if (!choices.containsKey(mode)) mode='brightness'
    Map built=builtinDefaults(mode);Map saved=defaultsFor(mode)
    Map v=built+saved.collectEntries { k,e -> [(k):e.value] }
    String prefix="defaultEdit_${mode}_"
    dynamicPage(name:'defaultsPage',title:'Function profile defaults',nextPage:'mainPage') {
        section('Function type') {
            input 'defaultEditMode','enum',title:'Function',options:choices,defaultValue:mode,required:false,submitOnChange:true
            paragraph 'Changes are saved as you edit them. They apply only to newly created profiles. Existing profiles can restore these starting settings explicitly.'
        }
        if (built.containsKey('minValue')) section('Value range') {
            ['minValue':'Minimum','maxValue':'Maximum','increment':'Output increment'].each { k,label -> input name:(prefix+k),type:'decimal',title:label,defaultValue:v[k],required:false,submitOnChange:true }
        }
        section('Rotation') {
            if (built.containsKey('sensitivity')) input name:(prefix+'sensitivity'),type:'decimal',title:'Value change per rotation step',defaultValue:v.sensitivity,required:false,submitOnChange:true
            if (built.containsKey('acceleration')) {
                input name:(prefix+'acceleration'),type:'bool',title:'Use acceleration',defaultValue:v.acceleration,submitOnChange:true
                if (settings[prefix+'acceleration']==true || (settings[prefix+'acceleration']==null && v.acceleration)) {
                    input name:(prefix+'fastThreshold'),type:'decimal',title:'Fast threshold (steps/sec)',defaultValue:v.fastThreshold,required:false,submitOnChange:true
                    input name:(prefix+'fastMultiplier'),type:'decimal',title:'Maximum multiplier',defaultValue:v.fastMultiplier,required:false,submitOnChange:true
                }
                input name:(prefix+'wrap'),type:'bool',title:'Wrap at limits',defaultValue:v.wrap,required:false,submitOnChange:true
            }
            input name:(prefix+'reverse'),type:'bool',title:'Reverse direction',defaultValue:v.reverse,required:false,submitOnChange:true
        }
        if (built.containsKey('timing')) section('Device synchronization and command timing') {
            input name:(prefix+'syncTarget'),type:'bool',title:'Synchronize with device',defaultValue:v.syncTarget,required:false,submitOnChange:true
            input name:(prefix+'timing'),type:'enum',title:'Send commands',options:[live:'While turning',final:'When rotation stops'],defaultValue:v.timing,required:false,submitOnChange:true
            input name:(prefix+'intervalMs'),type:'number',title:'Minimum command interval (ms)',range:'100..5000',defaultValue:v.intervalMs,required:false,submitOnChange:true
            input name:(prefix+'idleMs'),type:'number',title:'Rotation stop timeout (ms)',range:'300..5000',defaultValue:v.idleMs,required:false,submitOnChange:true
        }
        section {
            input 'saveFunctionDefaults','button',title:'Validate saved defaults',submitOnChange:true
            input 'clearFunctionDefaults','button',title:'Restore original defaults for this function',submitOnChange:true
            if (state.defaultsNotice) paragraph state.defaultsNotice
            href(name:'backController',page:'mainPage',title:'Back to controller')
        }
    }
}
void saveFunctionDefaults() {
    String mode=settings.defaultEditMode?.toString() ?: 'brightness'
    Map built=builtinDefaults(mode);Map saved=defaultsFor(mode);Map values=[:]
    built.each { key,value ->
        def v=settings["defaultEdit_${mode}_${key}".toString()]
        values[key]=[type:defaultsSchema()[key],value:v!=null?v:(saved[key]?.value!=null?saved[key].value:value)]
    }
    if (values.minValue && ((values.minValue.value as BigDecimal)>=(values.maxValue.value as BigDecimal) || (values.increment.value as BigDecimal)<=0)) { state.defaultsNotice='Minimum must be less than maximum and increment positive.';return }
    if (values.sensitivity && (values.sensitivity.value as BigDecimal)<=0) { state.defaultsNotice='Sensitivity must be positive.';return }
    Map all=state.functionDefaults ?: [:];all[mode]=values;state.functionDefaults=all
    state.defaultsNotice='Saved for new profiles.'
}
void clearFunctionDefaults() {
    String mode=settings.defaultEditMode?.toString() ?: 'brightness'
    Map all=state.functionDefaults ?: [:];all.remove(mode);state.functionDefaults=all
    settings.keySet().findAll { it.toString().startsWith("defaultEdit_${mode}_") }.toList().each { app.removeSetting(it.toString()) }
    state.defaultsNotice='Original defaults restored.'
}
