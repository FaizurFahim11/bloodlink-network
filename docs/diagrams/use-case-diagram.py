import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Ellipse, FancyBboxPatch

fig, ax = plt.subplots(figsize=(18, 12), dpi=110)
ax.set_xlim(0, 180); ax.set_ylim(0, 120); ax.axis("off")
ax.text(90, 117, "BloodLink Network — Use Case Diagram", ha="center", fontsize=20, weight="bold")

def boundary(x, y, w, h, title, color):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.4", fc=color, ec="#333", lw=1.5, alpha=0.35))
    ax.text(x + w/2, y + h - 2.5, title, ha="center", fontsize=13, weight="bold")

def uc(x, y, text, key):
    ax.add_patch(Ellipse((x, y), 30, 6.4, fc="white", ec="#333", lw=1.2, zorder=3))
    ax.text(x, y, text, ha="center", va="center", fontsize=9.5, zorder=4)
    pos[key] = (x, y)

def actor(x, y, name, key, side):
    ax.add_patch(plt.Circle((x, y + 4), 1.4, fc="white", ec="black", lw=1.5))
    ax.plot([x, x], [y + 2.6, y - 1.5], "k", lw=1.5)
    ax.plot([x - 2.5, x + 2.5], [y + 1.2, y + 1.2], "k", lw=1.5)
    ax.plot([x, x - 2], [y - 1.5, y - 4.5], "k", lw=1.5); ax.plot([x, x + 2], [y - 1.5, y - 4.5], "k", lw=1.5)
    ax.text(x, y - 7, name, ha="center", fontsize=10.5, weight="bold")
    actors[key] = (x + (3 if side == "L" else -3), y)

pos, actors = {}, {}
boundary(25, 62, 58, 50, "Boston General Hospital (Hospital Enterprise)", "#BBDEFB")
boundary(97, 62, 58, 50, "Regional Blood Center (Blood Bank Enterprise)", "#FFCDD2")
boundary(55, 4, 70, 50, "BloodLink Ecosystem (System Administration)", "#E0E0E0")

# hospital
uc(54, 104, "Manage patients (CRUD)", "pat"); uc(54, 96, "Submit blood request", "sub")
uc(54, 88, "Track / cancel own requests", "trk"); uc(54, 80, "Approve or reject request", "app")
uc(54, 72, "Confirm delivery received", "conf"); uc(54, 65.5, "Manage hospital staff", "hstaff")
# blood bank
uc(126, 104, "Accept order & send to lab", "acc"); uc(126, 96, "Dispatch units / reject order", "disp")
uc(126, 88, "Manage inventory & donors (CRUD)", "inv"); uc(126, 80, "Screen quarantined units", "scr")
uc(126, 72, "Crossmatch & reserve units", "xm"); uc(126, 65.5, "Manage blood bank staff", "bstaff")
# system
uc(90, 45, "Manage networks (CRUD)", "net"); uc(90, 37, "Manage enterprises (CRUD)", "ent")
uc(90, 29, "Manage user accounts (CRUD)", "usr"); uc(90, 21, "View ecosystem dashboard", "dash")
uc(90, 12, "Log in / update profile", "login")

actor(10, 96, "Doctor", "doc", "L"); actor(10, 72, "Hospital Admin", "ha", "L")
actor(170, 96, "Blood Bank Admin", "bb", "R"); actor(170, 72, "Lab Technician", "lab", "R")
actor(25, 30, "System Admin", "sys", "L")

def link(a, u, color="#444", style="-"):
    (ux, uy), (axx, ay) = pos[u], actors[a]
    ex = ux - 15 if axx < ux else ux + 15
    ax.plot([axx, ex], [ay, uy], color=color, lw=1, zorder=1)
for u in ["pat", "sub", "trk"]: link("doc", u)
for u in ["app", "conf", "hstaff"]: link("ha", u)
for u in ["acc", "disp", "inv", "bstaff"]: link("bb", u)
for u in ["scr", "xm"]: link("lab", u)
for u in ["net", "ent", "usr", "dash", "login"]: link("sys", u)

def wr(a, b, label, color):
    (x1, y1), (x2, y2) = pos[a], pos[b]
    ax.annotate("", xy=(x2, y2), xytext=(x1, y1), arrowprops=dict(arrowstyle="-|>", color=color, lw=2.2, ls="--",
                connectionstyle="arc3,rad=0.25", shrinkA=18, shrinkB=18), zorder=2)
    ax.text((x1 + x2)/2, (y1 + y2)/2 + 2.2, label, ha="center", fontsize=9, color=color, weight="bold",
            bbox=dict(fc="white", ec=color, boxstyle="round,pad=0.25"), zorder=6)
wr("sub", "app", "WR1 PatientBloodRequest", "#6A1B9A")
wr("app", "acc", "WR2 BloodSupplyRequest (inter-enterprise)", "#C62828")
wr("acc", "xm", "WR3 CrossmatchTestRequest", "#6A1B9A")
wr("disp", "conf", "WR4 BloodDeliveryRequest (inter-enterprise)", "#C62828")
ax.text(3, 2, "Every actor also uses 'Log in / update profile'.  Dashed arrows = work requests that move work between organizations.",
        fontsize=9.5, color="#555")
plt.savefig("use-case-diagram.png", bbox_inches="tight", facecolor="white")
