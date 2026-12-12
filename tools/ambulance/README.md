# Ambulanța FlowCity (FC-MED-001)

Modelul, texturile și sirena ambulanței fVehicle sunt generate de scripturile din acest folder.

```
python3 tools/ambulance/gen.py /tmp/amb      # modele JSON + texturi PNG + .bbmodel
python3 tools/ambulance/render.py /tmp/amb   # vederi de control
python3 tools/ambulance/siren.py             # sirena (wav -> ogg cu ffmpeg)
```

- Geometria e descrisă la scară reală (1 unitate = 1/16 bloc) și micșorată cu 7/6, ca să încapă în limitele -16..32 ale modelelor vanilla. `vehicles/ambulance.json` are `body.scale = 1.167`.
- Fața dubei e spre +z; partea stângă (șofer) e +x.
- Texturile laterale, față, spate și sus sunt pictate „proiectat”: fiecare față ia bucata ei din vederea respectivă, așa că dungile și textele continuă peste mai multe elemente.
- Copiază rezultatul în `mod/src/main/resources/assets/fvehicle/models/vehicle/flow/` și `textures/vehicle/flow/ambulance/`.
- Proiectul editabil e în `art/ambulance/blockbench/`.
