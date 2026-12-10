import json, os
from PIL import Image
import os
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','mod','src','main','resources')
A=R+'/assets/flowcitycore'; D=R+'/data/flowcitycore/loot_tables/blocks'
# paleta: 8x8 celule, fiecare 8px; uv in spatiul 0..16 => celula = 2 unitati
PAL=['#2b2f38','#3b4252','#5b6577','#8a94a6','#c9d1dc','#f4f6f9','#d93636','#7a1d1d',
 '#f2b01e','#8a5f0b','#2fbf5b','#14602c','#f26a1b','#9a3c07','#2f6fe0','#163a7a',
 '#111317','#22d3ee','#0b3b44','#e8e1c8','#6b7280','#b8861f','#1f2937','#a3341f',
 '#d5dbe3','#bfe3f2','#a9794a','#f6f1e3','#0f8b8d','#6b4423']
N={}
img=Image.new('RGBA',(64,64),(0,0,0,0))
for i,c in enumerate(PAL):
    x,y=i%8,i//8
    rgb=tuple(int(c[j:j+2],16) for j in (1,3,5))
    for px in range(8):
        for py in range(8): img.putpixel((x*8+px,y*8+py),rgb+(255,))
    N[c]=i
img.save(A+'/textures/block/props_pal.png')
def uv(i):
    x,y=i%8,i//8
    return [x*2+.5,y*2+.5,x*2+1.5,y*2+1.5]
CI={k:N[v] for k,v in {'dark':'#2b2f38','steel':'#3b4252','grey':'#5b6577','light':'#8a94a6','pale':'#c9d1dc','white':'#f4f6f9','red':'#d93636','dred':'#7a1d1d','yel':'#f2b01e','dyel':'#8a5f0b','grn':'#2fbf5b','dgrn':'#14602c','org':'#f26a1b','dorg':'#9a3c07','blue':'#2f6fe0','dblue':'#163a7a','black':'#111317','cyan':'#22d3ee','dcyan':'#0b3b44','cream':'#e8e1c8','slate':'#6b7280','gold':'#b8861f','night':'#1f2937','rust':'#a3341f','chrome':'#d5dbe3','lblue':'#bfe3f2','wood':'#a9794a','paper':'#f6f1e3','teal':'#0f8b8d','brown':'#6b4423'}.items()}
FACES=['north','south','east','west','up','down']
def box(a,b,col,over=None,glow=(),rot=None):
    over=over or {}
    f={}
    for n in FACES:
        c=over.get(n,col)
        d={'uv':uv(CI[c]),'texture':'#0'}
        if n in glow or 'all' in glow: d['forge_data']={'block_light':15,'sky_light':0}
        f[n]=d
    e={'from':a,'to':b,'faces':f}
    if rot: e['rotation']={'angle':rot[0],'axis':rot[1],'origin':rot[2]}
    return e
def write_model(name,els,gui=(30,225,0,.62)):
    m={'credit':'FlowCity - model original','texture_size':[16,16],
       'textures':{'0':'flowcitycore:block/props_pal','particle':'flowcitycore:block/props_pal'},
       'elements':els,
       'display':{'gui':{'rotation':[gui[0],gui[1],gui[2]],'scale':[gui[3]]*3},
                  'ground':{'scale':[.4,.4,.4]},
                  'fixed':{'scale':[gui[3]]*3},
                  'thirdperson_righthand':{'scale':[.4,.4,.4]}}}
    json.dump(m,open(f'{A}/models/block/{name}.json','w'),indent=1)
def state_simple(name):
    s={'variants':{f'facing={d}':{'model':f'flowcitycore:block/{name}',**({'y':y} if y else {})} for d,y in (('north',0),('east',90),('south',180),('west',270))}}
    json.dump(s,open(f'{A}/blockstates/{name}.json','w'),indent=1)
def item(name): json.dump({'parent':f'flowcitycore:block/{name}'},open(f'{A}/models/item/{name}.json','w'))
def loot(name): json.dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'flowcitycore:{name}'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},open(f'{D}/{name}.json','w'))

# 1) terminal FlowPay (fata = north)
t=[box([3,0,4],[13,1.5,13],'dark'),
   box([6.5,1.5,7],[9.5,6,10],'steel'),
   box([4,5,5],[12,13,8],'night',{'north':'dark'},rot=(-22.5,'x',[8,6,6.5])),
   box([4.6,5.6,4.7],[11.4,12.4,4.95],'dcyan',{},glow=('all',),rot=(-22.5,'x',[8,6,6.5])),
   box([5.5,6.5,4.6],[10.5,7.4,4.9],'cyan',{},glow=('all',),rot=(-22.5,'x',[8,6,6.5])),
   box([5.5,8.1,4.6],[7.5,9.1,4.9],'grn',{},glow=('all',),rot=(-22.5,'x',[8,6,6.5])),
   box([5,1.5,3.5],[11,2.2,6.5],'slate'),
   box([6,2.2,4.2],[10,2.6,6],'black')]
write_model('flowpay_terminal',t); state_simple('flowpay_terminal')

# 2) semafor: 3 modele (rosu/galben/verde aprins)
def semafor(on):
    e=[box([7,0,7],[9,1,9],'steel'),box([6.5,0,6.5],[9.5,1.2,9.5],'dark'),
       box([7.2,1,7.2],[8.8,10,8.8],'grey'),
       box([4.5,8,5.5],[11.5,16,9.5],'dark'),
       box([4.5,15.4,4.8],[11.5,16,10.2],'steel')]
    lamps=[('red',14.2,'dred','red'),('yel',11.7,'dyel','yel'),('grn',9.2,'dgrn','grn')]
    for key,y,dim,lit in lamps:
        on_=(key==on)
        c=lit if on_ else dim
        e.append(box([6,y-.1,5.1],[10,y+1.7,5.5],c,{},glow=('north',) if on_ else ()))
        e.append(box([5.6,y+1.7,4.7],[10.4,y+2.1,5.7],'black'))
    return e
for on in ('red','yel','grn'): write_model('semafor_'+on,semafor(on),(30,225,0,.55))

# 3) con trafic
con=[box([2.5,0,2.5],[13.5,1,13.5],'dark'),box([4,1,4],[12,3,12],'org'),box([5,3,5],[11,6,11],'org'),
     box([4.7,3,4.7],[11.3,4.2,11.3],'white'),box([5.7,6,5.7],[10.3,10,10.3],'org'),
     box([5.45,7,5.45],[10.55,8.2,10.55],'white'),box([6.7,10,6.7],[9.3,13,9.3],'org'),box([6.5,13,6.5],[9.5,13.6,9.5],'dorg')]
write_model('con_trafic',con); state_simple('con_trafic')

# 4) bariera
b=[box([1,0,6],[3,9,10],'steel'),box([13,0,6],[15,9,10],'steel'),
   box([0,0,5],[4,1,11],'dark'),box([12,0,5],[16,1,11],'dark')]
for i in range(8):
    c='red' if i%2==0 else 'white'
    b.append(box([i*2,9,6.4],[i*2+2,13,9.6],c))
b.append(box([0,13,6.4],[16,14,9.6],'dark'))
b.append(box([6.2,4,5.4],[9.8,6,6],'yel',{},glow=('north',)))
write_model('bariera_drum',b); state_simple('bariera_drum')

# 5) pompa benzina
p=[box([2,0,3],[14,1,13],'dark'),box([3,1,4],[13,15,12],'rust',{'north':'night'}),
   box([2.6,14,3.6],[13.4,16,12.4],'dark'),
   box([4,10,3.7],[12,13.5,4],'dcyan',{},glow=('north',)),
   box([4.8,11,3.6],[11.2,12,3.9],'cyan',{},glow=('north',)),
   box([4,6,3.7],[8,9.5,4],'grey'),box([4.6,6.6,3.6],[7.4,8.4,3.8],'black'),
   box([9,5.5,3.2],[12,9.5,4],'dark'),box([9.5,5.8,2.8],[11.5,8.2,3.3],'yel'),
   box([9.4,9.5,3],[10.2,12,3.7],'black'),
   box([12.5,3,6],[15,5,10],'dark'),box([13.5,5,7.4],[14.2,9.5,8.6],'black'),
   box([4,2.5,3.7],[12,4.5,4],'slate')]
write_model('pompa_benzina',p); state_simple('pompa_benzina')

# semafor blockstate
sv={}
for d,y in (('north',0),('east',90),('south',180),('west',270)):
    for sig,mod in (('red','red'),('yellow','yel'),('green','grn')):
        sv[f'facing={d},signal={sig}']={'model':f'flowcitycore:block/semafor_{mod}',**({'y':y} if y else {})}
json.dump({'variants':sv},open(A+'/blockstates/semafor.json','w'),indent=1)
json.dump({'parent':'flowcitycore:block/semafor_grn'},open(A+'/models/item/semafor.json','w'))


# ---------------- MEDICAL ----------------
def B(a,b,c,over=None,glow=(),rot=None): return box(a,b,c,over,glow,rot)
med={}
# defibrilator de masa
med['defibrilator_masa']=[B([2,0,4],[14,1,12],'steel'),B([3,1,5],[13,8,11],'red'),B([5,8,6.5],[11,9,9.5],'dark'),
  B([4,5,4.7],[9,7.5,5],'dcyan',glow=('all',)),B([4.6,6,4.6],[8.4,6.4,4.9],'grn',glow=('all',)),
  B([10,5.2,4.6],[12,6.8,5],'yel',glow=('all',)),B([4,2,4.7],[12,3.4,5],'white'),
  B([1,2,6],[3,6.5,10],'dark'),B([13,2,6],[15,6.5,10],'dark'),B([1.2,6.5,7],[2.8,7.2,9],'org'),B([13.2,6.5,7],[14.8,7.2,9],'org')]
# targa
tg=[B([3,4,1],[13,5,15],'steel'),B([3.5,5,1.5],[12.5,7,14.5],'blue'),B([4.5,7,2],[11.5,8.2,5.5],'white'),
    B([3.5,7,6.5],[12.5,7.7,13.5],'pale'),B([3,5,1.5],[3.5,8.4,14.5],'chrome'),B([12.5,5,1.5],[13,8.4,14.5],'chrome'),
    B([7,0.8,2],[9,4,3.4],'steel'),B([7,0.8,12.6],[9,4,14],'steel'),B([3,1.6,1],[13,2.2,2.6],'steel'),B([3,1.6,13.4],[13,2.2,15],'steel')]
for x in (3,11): 
    for z in (1,13): tg.append(B([x,0,z],[x+2,1.8,z+2],'dark'))
tg+= [B([3.2,5.6,6.8],[12.8,6.6,7.2],'dgrn')]
med['targa_ambulanta']=tg
# monitor de puls
med['monitor_puls']=[B([4,0,4],[12,1,12],'dark'),B([7.4,1,7.4],[8.6,9,8.6],'steel'),B([3,9,6],[13,15,9],'night'),
  B([3.8,9.8,5.8],[12.2,14.2,6],'dcyan',glow=('all',)),B([4.4,11.8,5.7],[7.6,12.4,5.85],'grn',glow=('all',)),
  B([8,12.4,5.7],[11.6,13,5.85],'red',glow=('all',)),B([4.4,10.4,5.7],[6.4,11.2,5.85],'yel',glow=('all',)),
  B([8.6,10.4,5.7],[11.6,11.2,5.85],'cyan',glow=('all',)),B([5,14.2,8.5],[11,15.4,9.6],'dark')]
# stativ perfuzie
med['stativ_perfuzie']=[B([2.5,0,7.2],[13.5,1,8.8],'steel'),B([7.2,0,2.5],[8.8,1,13.5],'steel'),
  B([7.5,1,7.5],[8.5,15,8.5],'chrome'),B([4.5,14.4,7.5],[11.5,15.4,8.5],'chrome'),
  B([4.4,9,7],[7,14.2,9],'lblue'),B([4.6,9.3,7.2],[6.8,11.5,8.8],'cyan'),B([9,9.4,7],[11.6,14.2,9],'rust'),B([9.2,9.7,7.2],[11.4,11.6,8.8],'red'),
  B([5.5,5,7.7],[6,9,8.3],'white'),B([10,5,7.7],[10.5,9.4,8.3],'white'),B([5.2,4.6,7.4],[6.3,5.2,8.6],'steel')]
for x,z in ((2.5,7),(13,7),(7,2.5),(7,13)): med['stativ_perfuzie'].append(B([x-.6 if x<5 or x>10 else x,0,z],[x+1.4 if x<5 or x>10 else x+2,1.6,z+2],'black'))
# scaun cu rotile
med['scaun_rotile']=[B([3,5,3],[13,6.2,12],'black'),B([3,6,11.4],[13,15,12.6],'black'),B([2.4,8,4],[3.4,9,11],'steel'),B([12.6,8,4],[13.6,9,11],'steel'),
  B([2.6,5,3],[3.2,8,4],'steel'),B([12.8,5,3],[13.4,8,4],'steel'),B([1,0.5,4.5],[2.2,8.5,10.5],'dark'),B([13.8,0.5,4.5],[15,8.5,10.5],'dark'),
  B([0.8,1,5],[1,8,10],'chrome'),B([15,1,5],[15.2,8,10],'chrome'),B([3.5,0,1.4],[4.5,2,2.8],'dark'),B([11.5,0,1.4],[12.5,2,2.8],'dark'),
  B([3.8,2,2],[4.2,5,3.2],'steel'),B([11.8,2,2],[12.2,5,3.2],'steel'),B([4,2.4,0.4],[12,3.2,3],'steel'),B([3,13.5,12.6],[3.8,15.5,14.6],'steel'),B([12.2,13.5,12.6],[13,15.5,14.6],'steel')]
# lampa operatie
med['lampa_operatie']=[B([4,0,6],[12,1,12],'steel'),B([7.4,1,8.4],[8.6,10.5,9.6],'chrome'),B([7.4,10,4],[8.6,11,9.6],'chrome'),
  B([3,11,0.5],[13,13.2,7.5],'white'),B([2.6,11.2,0.1],[13.4,12,7.9],'chrome'),
  B([4,10.7,1.5],[12,11,6.5],'cream',glow=('all',)),B([5.5,13.2,3],[10.5,13.8,5],'steel')]
# birou medic
med['birou_medic']=[B([0,10,2],[16,12,14],'wood'),B([0.5,0,3],[4.5,10,13],'brown'),B([11.5,0,3],[15.5,10,13],'brown'),B([4.5,2,12.4],[11.5,10,13],'brown'),
  B([1.2,2,2.8],[3.8,3,3],'wood'),B([1.2,5.5,2.8],[3.8,6.5,3],'wood'),B([2.2,6.8,2.7],[2.8,7.2,2.9],'gold'),B([2.2,3.3,2.7],[2.8,3.7,2.9],'gold'),
  B([5,12,8.4],[11,16,9.2],'night'),B([5.4,12.6,8.3],[10.6,15.6,8.4],'dcyan',glow=('all',)),B([6,13.5,8.25],[9,13.9,8.3],'cyan',glow=('all',)),
  B([7.3,12,8.8],[8.7,13,10],'dark'),B([5,12,4.8],[11,12.5,6.8],'dark'),B([12.4,12,4],[14.6,12.2,7],'paper'),B([13,12.2,4.4],[13.8,12.4,5],'red'),
  B([1.2,12,9],[3,14.5,10.8],'white'),B([1.5,14.5,9.3],[2.7,14.8,10.5],'red')]
# cantar medical
med['cantar_medical']=[B([3,0,3],[13,1.5,13],'steel'),B([3.4,1.5,3.4],[12.6,2,12.6],'dark'),B([6.6,2,9.6],[9.4,13,11.6],'chrome'),
  B([5.5,12,8.2],[10.5,15,11.6],'night'),B([6,12.6,8.1],[10,14.4,8.2],'dcyan',glow=('all',)),B([6.8,13.2,8.0],[8.6,13.8,8.1],'grn',glow=('all',)),
  B([9.4,3,10],[10,13,11],'white'),B([8.4,9,8.6],[11.6,9.6,11.2],'steel'),B([3.4,1.6,3.4],[5,1.8,5],'yel')]
# vitrina medicamente
vt=[B([1,0,3],[15,2,13],'white'),B([1,0,11.6],[15,16,13],'pale'),B([1,0,3],[2,16,13],'white'),B([14,0,3],[15,16,13],'white'),B([1,15,3],[15,16,13],'white'),
    B([7.6,2,3],[8.4,15,3.5],'chrome')]
for y in (5.4,9.4,13.0): vt.append(B([2,y,3.5],[14,y+.4,11.6],'chrome'))
cols=['red','org','cyan','white','grn','blue','yel','rust']
i=0
for y in (2,5.8,9.8):
    for x in (2.6,5.2,8.6,11.2):
        h=2.2+((i*7)%3)*.6; c=cols[i%len(cols)]
        vt.append(B([x,y,5+(i%3)*1.2],[x+2,y+h,7+(i%3)*1.2],c)); vt.append(B([x+.4,y+h,5.4+(i%3)*1.2],[x+1.6,y+h+.6,6.6+(i%3)*1.2],'white')); i+=1
vt+=[B([6.2,13.6,2.9],[9.8,15.2,3],'red'),B([7.5,13.7,2.85],[8.5,15.1,2.95],'white'),B([6.3,14.1,2.85],[9.7,14.7,2.95],'white')]
med['vitrina_medicamente']=vt
# raft analize
rf=[B([1,0,4.5],[2,16,11.5],'steel'),B([14,0,4.5],[15,16,11.5],'steel'),B([2,2,11],[14,16,11.5],'grey')]
for y in (0,5.4,10.8,15): rf.append(B([1,y,4.5],[15,y+1,11.5],'chrome'))
fc=['blue','red','grn','yel','teal','org','white','dblue']
for k in range(8): rf.append(B([2.2+k*.9,1,5.2],[3+k*.9,6.2 if k%2 else 5.6,10.5],fc[k]))
for k in range(5): rf.append(B([9.8+k*.8,6.4,5.4],[10.4+k*.8,10.4,6],'cyan' if k%2 else 'red')); 
rf.append(B([9.4,6.4,5.2],[14,7,6.6],'dark'))
for k in range(4): rf.append(B([2.4+k*2.6,11.8,5.2],[4.4+k*2.6,14.4,10.6],fc[(k*2)%8]))
rf.append(B([2.4,11.8,4.9],[4.4,12.4,5.2],'paper'))
med['raft_analize']=rf
MEDSHAPES={'defibrilator_masa':[1,0,4,15,9,12],'targa_ambulanta':[3,0,1,13,8.4,15],'monitor_puls':[3,0,4,13,15.4,12],'stativ_perfuzie':[2.5,0,2.5,13.5,16,13.5],
 'scaun_rotile':[0.8,0,0.4,15.2,15.5,14.6],'lampa_operatie':[2.6,0,0.1,13.4,14,12],'birou_medic':[0,0,2,16,16,14],'cantar_medical':[3,0,3,13,15,13],
 'vitrina_medicamente':[1,0,3,15,16,13],'raft_analize':[1,0,4.5,15,16,11.5]}
for n,els in med.items(): write_model(n,els,(30,225,0,.5)); state_simple(n); item(n); loot(n)
# lampa de operatie comutabila: model aprins (cu panou luminos) + model stins; blockstate cu facing + lit
def lamp(on):
    return [B([4,0,6],[12,1,12],'steel'),B([7.4,1,8.4],[8.6,10.5,9.6],'chrome'),B([7.4,10,4],[8.6,11,9.6],'chrome'),
      B([3,11,0.5],[13,13.2,7.5],'white'),B([2.6,11.2,0.1],[13.4,12,7.9],'chrome'),
      B([4,10.7,1.5],[12,11,6.5],'cream' if on else 'slate',glow=('all',) if on else ()),B([5.5,13.2,3],[10.5,13.8,5],'steel')]
write_model('lampa_operatie',lamp(True),(30,225,0,.5)); write_model('lampa_operatie_off',lamp(False),(30,225,0,.5))
lv={}
for d,y in (('north',0),('east',90),('south',180),('west',270)):
    for lit,mod in (('true','lampa_operatie'),('false','lampa_operatie_off')):
        lv[f'facing={d},lit={lit}']={'model':f'flowcitycore:block/{mod}',**({'y':y} if y else {})}
json.dump({'variants':lv},open(A+'/blockstates/lampa_operatie.json','w'),indent=1)
json.dump(MEDSHAPES,open('/tmp/medshapes.json','w'))
names={'flowpay_terminal':'Terminal FlowPay','semafor':'Semafor','con_trafic':'Con de trafic','bariera_drum':'Barieră rutieră','pompa_benzina':'Pompă de benzină',
 'defibrilator_masa':'Defibrilator de masă','targa_ambulanta':'Targă de ambulanță','monitor_puls':'Monitor de puls','stativ_perfuzie':'Stativ cu perfuzie','scaun_rotile':'Scaun cu rotile',
 'lampa_operatie':'Lampă de operație','birou_medic':'Birou de cabinet medical','cantar_medical':'Cântar medical','vitrina_medicamente':'Vitrină cu medicamente','raft_analize':'Raft cu analize'}
en={'flowpay_terminal':'FlowPay Terminal','semafor':'Traffic Light','con_trafic':'Traffic Cone','bariera_drum':'Road Barrier','pompa_benzina':'Fuel Pump',
 'defibrilator_masa':'Tabletop Defibrillator','targa_ambulanta':'Ambulance Stretcher','monitor_puls':'Pulse Monitor','stativ_perfuzie':'IV Drip Stand','scaun_rotile':'Wheelchair',
 'lampa_operatie':'Surgical Lamp','birou_medic':'Medical Office Desk','cantar_medical':'Medical Scale','vitrina_medicamente':'Medicine Cabinet','raft_analize':'Lab Results Shelf'}
for n in ('flowpay_terminal','con_trafic','bariera_drum','pompa_benzina'): item(n)
for n in ('flowpay_terminal','semafor','con_trafic','bariera_drum','pompa_benzina'): loot(n)
for lang,tr in (('ro_ro',names),('en_us',en)):
    p=f'{A}/lang/{lang}.json'; s=open(p).read().rstrip()
    assert s.endswith('}')
    add=''.join(f',\n  "block.flowcitycore.{k}": "{v}"' for k,v in tr.items() if f'block.flowcitycore.{k}"' not in s)
    s=s[:-1].rstrip()+add+'\n}\n'
    open(p,'w').write(s); json.loads(s)
print('ok')
