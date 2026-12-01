// Dummy data used while the Servlet API is not ready. Shape = JSON the backend will return.
const MOCK_LISTINGS = [
  {id:1, name:"AWP | Medusa",                      category:"Rifles",  condition:"Field-Tested", wear:0.3303, price:231.00, seller:"nova"},
  {id:2, name:"AK-47 | Fire Serpent",              category:"Rifles",  condition:"Field-Tested", wear:0.3389, price:189.50, seller:"kiro"},
  {id:3, name:"Specialist Gloves | Crimson Kimono",category:"Gloves",  condition:"Well-Worn",    wear:0.3838, price:142.50, seller:"mai"},
  {id:4, name:"AK-47 | Fire Serpent",              category:"Rifles",  condition:"Factory New",  wear:0.0698, price:722.22, seller:"dung"},
  {id:5, name:"M4A1-S | Welcome to the Jungle",    category:"Rifles",  condition:"Factory New",  wear:0.0412, price:96.80,  seller:"linh"},
  {id:6, name:"M9 Bayonet | Doppler",              category:"Knives",  condition:"Factory New",  wear:0.0121, price:612.00, seller:"nova"},
  {id:7, name:"Karambit | Marble Fade",            category:"Knives",  condition:"Factory New",  wear:0.0533, price:1090.00,seller:"kiro"},
  {id:8, name:"Desert Eagle | Blaze",              category:"Pistols", condition:"Factory New",  wear:0.0089, price:540.00, seller:"mai"},
  {id:9, name:"USP-S | Kill Confirmed",            category:"Pistols", condition:"Minimal Wear", wear:0.0921, price:58.40,  seller:"dung"},
  {id:10,name:"P90 | Asiimov",                     category:"SMGs",    condition:"Battle-Scarred",wear:0.6120,price:9.75,   seller:"linh"},
  {id:11,name:"Sport Gloves | Vice",               category:"Gloves",  condition:"Minimal Wear", wear:0.1104, price:880.00, seller:"nova"},
  {id:12,name:"Negev | Power Loader",              category:"Heavy",   condition:"Field-Tested", wear:0.2210, price:4.20,   seller:"kiro"}
];

// Past transactions so the history page is not empty in demo mode.
const SEED_TX = [
  {id:9001, itemName:"Glock-18 | Fade",   condition:"Factory New",  price:320.00, buyer:"kiro", seller:"nova", status:"COMPLETED", createdAt:"2026-11-02T09:15:00Z"},
  {id:9002, itemName:"MP9 | Hypnotic",    condition:"Minimal Wear", price:12.40,  buyer:"nova", seller:"mai",  status:"COMPLETED", createdAt:"2026-11-05T14:40:00Z"},
  {id:9003, itemName:"AWP | Redline",     condition:"Field-Tested", price:28.90,  buyer:"mai",  seller:"nova", status:"COMPLETED", createdAt:"2026-11-08T20:05:00Z"}
];

// Accounts for the admin panel. Log in as admin@market.local / demo123 to open it.
const MOCK_USERS = [
  {username:"admin", email:"admin@market.local", role:"ADMIN",  joinedAt:"2026-09-01T00:00:00Z"},
  {username:"nova",  email:"nova@x.com",  role:"MEMBER", joinedAt:"2026-09-12T00:00:00Z"},
  {username:"kiro",  email:"kiro@x.com",  role:"MEMBER", joinedAt:"2026-09-20T00:00:00Z"},
  {username:"mai",   email:"mai@x.com",   role:"MEMBER", joinedAt:"2026-10-03T00:00:00Z"},
  {username:"dung",  email:"dung@x.com",  role:"MEMBER", joinedAt:"2026-10-15T00:00:00Z"},
  {username:"linh",  email:"linh@x.com",  role:"MEMBER", joinedAt:"2026-10-28T00:00:00Z"}
];
const SEED_REPORTS = [
  {id:1, listingId:10, listingName:"P90 | Asiimov",   reporter:"mai",  reason:"Wrong float or exterior", details:"Listed float does not match the inspect link.", status:"OPEN",      createdAt:"2026-11-09T08:30:00Z"},
  {id:2, listingId:7,  listingName:"Karambit | Marble Fade", reporter:"dung", reason:"Scam or fraud", details:"Price is far below market, seller may not own the item.", status:"OPEN", createdAt:"2026-11-10T16:10:00Z"},
  {id:3, listingId:3,  listingName:"Specialist Gloves | Crimson Kimono", reporter:"linh", reason:"Other", details:"", status:"DISMISSED", createdAt:"2026-11-06T11:00:00Z"}
];
